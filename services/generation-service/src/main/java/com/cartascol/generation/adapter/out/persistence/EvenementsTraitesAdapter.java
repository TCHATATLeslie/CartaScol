package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.application.port.out.EvenementsTraites;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
class EvenementsTraitesAdapter implements EvenementsTraites {

    private final EntityManager em;
    private final EvenementTraiteJpaRepository jpa;

    EvenementsTraitesAdapter(EntityManager em, EvenementTraiteJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public boolean dejaTraite(UUID eventId) {
        return jpa.existsById(eventId);
    }

    @Override
    public void marquer(UUID eventId, String type) {
        em.persist(new EvenementTraiteEntity(eventId, type));
    }
}
