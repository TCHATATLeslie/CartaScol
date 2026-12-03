package com.cartascol.generation.application.service;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoValidee;
import com.cartascol.events.Topics;
import com.cartascol.generation.application.port.in.MettreAJourElevesUseCase;
import com.cartascol.generation.application.port.out.ElevesPretsRepository;
import com.cartascol.generation.application.port.out.EvenementsTraites;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Projection locale des élèves : eleves.importes les ajoute, photo.validee leur donne une photo. */
@Service
public class ElevesPretsService implements MettreAJourElevesUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ElevesPretsService.class);

    private final ElevesPretsRepository eleves;
    private final EvenementsTraites traites;

    public ElevesPretsService(ElevesPretsRepository eleves, EvenementsTraites traites) {
        this.eleves = eleves;
        this.traites = traites;
    }

    @Override
    @Transactional
    public void elevesImportes(UUID eventId, ElevesImportes payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        eleves.ajouterSiAbsents(payload.etablissementId(), payload.eleves());
        traites.marquer(eventId, Topics.ELEVES_IMPORTES);
    }

    @Override
    @Transactional
    public void photoValidee(UUID eventId, PhotoValidee payload) {
        if (traites.dejaTraite(eventId)) {
            return;
        }
        if (!eleves.attacherPhoto(payload.eleveId(), payload.imageId())) {
            LOG.warn("photo.validee pour un élève inconnu : {}", payload.eleveId());
        }
        traites.marquer(eventId, Topics.PHOTO_VALIDEE);
    }
}
