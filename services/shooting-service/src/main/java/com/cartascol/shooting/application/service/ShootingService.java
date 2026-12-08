package com.cartascol.shooting.application.service;

import com.cartascol.shooting.application.port.in.ConsulterShootingUseCase;
import com.cartascol.shooting.application.port.in.PlanifierSeanceUseCase;
import com.cartascol.shooting.application.port.out.PrisePhotoRepository;
import com.cartascol.shooting.application.port.out.SeanceRepository;
import com.cartascol.shooting.domain.exception.RessourceIntrouvableException;
import com.cartascol.shooting.domain.model.Avancement;
import com.cartascol.shooting.domain.model.PrisePhoto;
import com.cartascol.shooting.domain.model.Seance;
import com.cartascol.shooting.domain.model.StatutPhoto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ShootingService implements PlanifierSeanceUseCase, ConsulterShootingUseCase {

    private final SeanceRepository seances;
    private final PrisePhotoRepository prises;
    private final Clock horloge;

    public ShootingService(SeanceRepository seances, PrisePhotoRepository prises, Clock horloge) {
        this.seances = seances;
        this.prises = prises;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public Seance planifier(UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue) {
        Seance seance = Seance.planifier(etablissementId, classeId, photographeId, datePrevue, LocalDate.now(horloge));
        seances.enregistrer(seance);
        return seance;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Seance> seancesDuPhotographe(UUID photographeId) {
        return seances.duPhotographe(photographeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrisePhoto> prisesDeLaSeance(UUID seanceId) {
        Seance seance = seances.trouver(seanceId)
                .orElseThrow(() -> new RessourceIntrouvableException("séance introuvable : " + seanceId));
        return prises.deLaClasse(seance.getClasseId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrisePhoto> prisesParStatut(StatutPhoto statut, UUID classeId) {
        return prises.parStatut(statut, classeId);
    }

    @Override
    @Transactional(readOnly = true)
    public Avancement avancement(UUID classeId) {
        return new Avancement(classeId, prises.compterParStatut(classeId));
    }
}
