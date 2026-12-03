package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.events.ElevesImportes;
import com.cartascol.generation.application.port.out.ElevesPretsRepository;
import com.cartascol.generation.domain.model.EleveAvecPhoto;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
class ElevesPretsAdapter implements ElevesPretsRepository {

    private final EntityManager em;
    private final ElevePretJpaRepository jpa;

    ElevesPretsAdapter(EntityManager em, ElevePretJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void ajouterSiAbsents(UUID etablissementId, List<ElevesImportes.EleveImporte> eleves) {
        if (eleves.isEmpty()) {
            return;
        }
        Set<UUID> connus = jpa.connusParmi(eleves.stream().map(ElevesImportes.EleveImporte::eleveId).toList());
        eleves.stream()
                .filter(e -> !connus.contains(e.eleveId()))
                .forEach(e -> em.persist(new ElevePretEntity(e.eleveId(), etablissementId, e.classeId(),
                        e.matricule(), e.nom(), e.prenom())));
        em.flush();
    }

    @Override
    public boolean attacherPhoto(UUID eleveId, UUID imageId) {
        ElevePretEntity e = em.find(ElevePretEntity.class, eleveId);
        if (e == null) {
            return false;
        }
        e.imageTraiteeId = imageId;
        e.modifieLe = Instant.now();
        return true;
    }

    @Override
    public List<EleveAvecPhoto> prets(UUID etablissementId, Collection<UUID> classeIds) {
        return jpa.prets(etablissementId, classeIds).stream().map(ElevePretEntity::versDomaine).toList();
    }
}
