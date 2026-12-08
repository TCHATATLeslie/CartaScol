package com.cartascol.image.application.service;

import com.cartascol.events.PhotoTraitee;
import com.cartascol.image.application.port.in.TraiterPhotoUseCase;
import com.cartascol.image.application.port.out.EvenementsImagePublisher;
import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.model.Image;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

/**
 * Traitement en arrière-plan d'une photo : recadrage, normalisation, publication de photo.traitee.
 * - photo inexploitable : échec définitif, shooting-service la passe en REJETEE ;
 * - panne technique (stockage indisponible...) : l'exception remonte et RabbitMQ réessaie,
 *   jusqu'à MAX_TENTATIVES, puis la photo passe en échec.
 */
@Service
public class TraitementService implements TraiterPhotoUseCase {

    static final int MAX_TENTATIVES = 3;
    private static final Logger LOG = LoggerFactory.getLogger(TraitementService.class);

    private final ImageRepository images;
    private final StockagePhotos stockage;
    private final TraitementImage traitement;
    private final EvenementsImagePublisher evenements;
    private final Clock horloge;

    public TraitementService(ImageRepository images, StockagePhotos stockage, TraitementImage traitement,
                             EvenementsImagePublisher evenements, Clock horloge) {
        this.images = images;
        this.stockage = stockage;
        this.traitement = traitement;
        this.evenements = evenements;
        this.horloge = horloge;
    }

    @Override
    public void traiter(UUID imageId) {
        Image image = images.trouver(imageId).orElse(null);
        if (image == null) {
            LOG.warn("demande de traitement pour une image inconnue : {}", imageId);
            return;
        }
        if (image.estTerminee()) {
            return;
        }
        image.demarrerTraitement();
        images.enregistrer(image);
        try {
            TraitementImage.PhotoNormalisee photo = traitement.normaliser(stockage.lireBrute(image.getCleBrute()));
            stockage.deposerTraitee(image.cleTraiteePrevue(), photo.png());
            image.traitee(image.cleTraiteePrevue(), photo.scoreQualite(), horloge.instant());
        } catch (PhotoInexploitableException e) {
            image.echec(e.getMessage(), horloge.instant());
        } catch (RuntimeException e) {
            if (image.getNbTentatives() < MAX_TENTATIVES) {
                throw e;
            }
            LOG.error("abandon du traitement de {} après {} tentatives", imageId, image.getNbTentatives(), e);
            image.echec("traitement impossible après " + MAX_TENTATIVES + " tentatives : " + e.getMessage(),
                    horloge.instant());
        }
        images.enregistrer(image);
        evenements.photoTraitee(new PhotoTraitee(image.getId(), image.getEleveId(), image.getErreur() == null,
                image.getCleTraitee(), image.getScoreQualite(), image.getErreur()));
    }
}
