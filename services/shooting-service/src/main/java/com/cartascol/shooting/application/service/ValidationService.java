package com.cartascol.shooting.application.service;

import com.cartascol.events.PhotoValidee;
import com.cartascol.shooting.application.port.in.ValiderPhotoUseCase;
import com.cartascol.shooting.application.port.out.PhotoValideePublisher;
import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.domain.exception.RessourceIntrouvableException;
import com.cartascol.shooting.domain.model.PrisePhoto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Décision de l'opérateur sur une photo traitée. */
@Service
public class ValidationService implements ValiderPhotoUseCase {

    private final PrisePhotoRepository prises;
    private final PhotoValideePublisher publisher;
    private final Clock horloge;

    public ValidationService(PrisePhotoRepository prises, PhotoValideePublisher publisher, Clock horloge) {
        this.prises = prises;
        this.publisher = publisher;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public PrisePhoto valider(UUID priseId, UUID operateurId) {
        PrisePhoto prise = charger(priseId);
        prise.valider(operateurId, horloge.instant());
        prises.enregistrer(prise);
        publisher.publier(new PhotoValidee(prise.getEleveId(), prise.getImageId(), prise.getEtablissementId(),
                prise.getClasseId(), operateurId));
        return prise;
    }

    @Override
    @Transactional
    public PrisePhoto rejeter(UUID priseId, String motif) {
        PrisePhoto prise = charger(priseId);
        prise.rejeter(motif);
        prises.enregistrer(prise);
        return prise;
    }

    private PrisePhoto charger(UUID priseId) {
        return prises.trouver(priseId)
                .orElseThrow(() -> new RessourceIntrouvableException("prise de photo introuvable : " + priseId));
    }
}
