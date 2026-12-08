package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.application.port.out.SeanceRepository;
import com.cartascol.shooting.domain.model.Seance;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class SeanceAdapter implements SeanceRepository {

    private final EntityManager em;
    private final SeanceJpaRepository jpa;

    SeanceAdapter(EntityManager em, SeanceJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrer(Seance s) {
        em.persist(new SeanceEntity(s.getId(), s.getEtablissementId(), s.getClasseId(), s.getPhotographeId(),
                s.getDatePrevue(), s.getStatut()));
    }

    @Override
    public Optional<Seance> trouver(UUID id) {
        return jpa.findById(id).map(SeanceAdapter::versDomaine);
    }

    @Override
    public List<Seance> duPhotographe(UUID photographeId) {
        return jpa.findByPhotographeIdOrderByDatePrevueAsc(photographeId).stream().map(SeanceAdapter::versDomaine).toList();
    }

    private static Seance versDomaine(SeanceEntity e) {
        return Seance.reconstituer(e.id, e.etablissementId, e.classeId, e.photographeId, e.datePrevue, e.statut);
    }
}
