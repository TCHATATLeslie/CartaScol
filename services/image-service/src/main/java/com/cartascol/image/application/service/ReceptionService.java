package com.cartascol.image.application.service;

import com.cartascol.events.PhotoChargee;
import com.cartascol.image.application.port.in.RecevoirPhotoUseCase;
import com.cartascol.image.application.port.out.EvenementsImagePublisher;
import com.cartascol.image.application.port.out.FileTraitement;
import com.cartascol.image.application.port.out.ImageRepository;
import com.cartascol.image.application.port.out.StockagePhotos;
import com.cartascol.image.application.port.out.TraitementImage;
import com.cartascol.image.domain.exception.DonneeInvalideException;
import com.cartascol.image.domain.exception.PhotoInexploitableException;
import com.cartascol.image.domain.model.FormatPhoto;
import com.cartascol.image.domain.model.Image;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

/** Réception d'une photo envoyée par l'appli Flutter du photographe. */
@Service
public class ReceptionService implements RecevoirPhotoUseCase {

    private final TraitementImage traitement;
    private final StockagePhotos stockage;
    private final ImageRepository images;
    private final EvenementsImagePublisher evenements;
    private final FileTraitement file;
    private final Clock horloge;

    public ReceptionService(TraitementImage traitement, StockagePhotos stockage, ImageRepository images,
                            EvenementsImagePublisher evenements, FileTraitement file, Clock horloge) {
        this.traitement = traitement;
        this.stockage = stockage;
        this.images = images;
        this.evenements = evenements;
        this.file = file;
        this.horloge = horloge;
    }

    @Override
    public Image recevoir(UUID eleveId, UUID etablissementId, UUID seanceId, byte[] contenu) {
        if (contenu == null || contenu.length == 0) {
            throw new DonneeInvalideException("fichier", "le fichier est vide");
        }
        if (contenu.length > FormatPhoto.TAILLE_MAX_OCTETS) {
            throw new DonneeInvalideException("fichier", "fichier trop volumineux (8 Mo maximum)");
        }
        TraitementImage.Analyse analyse = traitement.analyser(contenu);
        if (!FormatPhoto.assezGrande(analyse.largeur(), analyse.hauteur())) {
            throw new PhotoInexploitableException("photo trop petite : " + analyse.largeur() + "x" + analyse.hauteur()
                    + ", minimum " + FormatPhoto.LARGEUR_MIN + "x" + FormatPhoto.HAUTEUR_MIN);
        }
        Image image = Image.recue(eleveId, etablissementId, seanceId, analyse.largeur(), analyse.hauteur(),
                analyse.extension(), horloge.instant());

        // D'abord le fichier, puis la base : une image en base a toujours son fichier
        stockage.deposerBrute(image.getCleBrute(), contenu, analyse.typeMime());
        images.enregistrer(image);
        evenements.photoChargee(new PhotoChargee(image.getId(), eleveId, seanceId, image.getCleBrute()));
        file.demander(image.getId());
        return image;
    }
}
