package com.cartascol.shooting.application.service;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.events.Topics;
import com.cartascol.shooting.application.port.in.RecevoirEvenementsUseCase;
import com.cartascol.shooting.application.port.out.EvenementsTraites;
import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.StatutPhoto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Fait avancer les prises de photo à partir des événements Kafka.
 * Chaque événement est marqué comme traité dans la même transaction : s'il revient, il est ignoré.
 */
@Service
public class EvenementsService implements RecevoirEvenementsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(EvenementsService.class);

    private final PrisePhotoRepository prises;
    private final EvenementsTraites traites;

    public EvenementsService(PrisePhotoRepository prises, EvenementsTraites traites) {
        this.prises = prises;
        this.traites = traites;
    }

    @Override
    @Transactional
    public void elevesImportes(UUID eventId, ElevesImportes payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        Set<UUID> connus = prises.elevesDejaConnus(payload.eleves().stream().map(ElevesImportes.EleveImporte::eleveId).toList());
        List<PrisePhoto> nouvelles = payload.eleves().stream()
                .filter(e -> !connus.contains(e.eleveId()))
                .map(e -> PrisePhoto.nouvelle(e.eleveId(), e.classeId(), payload.etablissementId(),
                        e.nom() + " " + e.prenom()))
                .toList();
        prises.enregistrerNouvelles(nouvelles);
        traites.marquer(eventId, Topics.ELEVES_IMPORTES);
    }

    @Override
    @Transactional
    public void photoChargee(UUID eventId, PhotoChargee payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        prises.parEleve(payload.eleveId()).ifPresentOrElse(prise -> {
            if (payload.imageId().equals(prise.getImageId())) {
                // photo.traitee de cette image est arrivé en premier et l'a déjà prise en compte
                return;
            }
            prise.photoChargee(payload.imageId(), payload.seanceId());
            prises.enregistrer(prise);
        }, () -> LOG.warn("photo.chargee pour un élève inconnu : {}", payload.eleveId()));
        traites.marquer(eventId, Topics.PHOTO_CHARGEE);
    }

    @Override
    @Transactional
    public void photoTraitee(UUID eventId, PhotoTraitee payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        prises.parEleve(payload.eleveId()).ifPresentOrElse(prise -> {
            if (attendUnePhoto(prise) && !payload.imageId().equals(prise.getImageId())) {
                // Les topics sont indépendants : photo.traitee peut arriver avant photo.chargee.
                // Une photo traitée a forcément été chargée, on enregistre donc les deux étapes.
                prise.photoChargee(payload.imageId(), null);
            }
            if (prise.photoTraitee(payload.imageId(), payload.succes(), payload.erreur())) {
                prises.enregistrer(prise);
            } else {
                LOG.info("photo.traitee ignoré : l'image {} a été remplacée", payload.imageId());
            }
        }, () -> LOG.warn("photo.traitee pour un élève inconnu : {}", payload.eleveId()));
        traites.marquer(eventId, Topics.PHOTO_TRAITEE);
    }

    private static boolean attendUnePhoto(PrisePhoto prise) {
        return prise.getStatut() == StatutPhoto.EN_ATTENTE || prise.getStatut() == StatutPhoto.REJETEE;
    }
}
