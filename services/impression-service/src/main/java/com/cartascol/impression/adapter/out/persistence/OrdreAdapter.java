package com.cartascol.impression.adapter.out.persistence;

import com.cartascol.impression.application.port.out.OrdreRepository;
import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.OrdreImpression;
import com.cartascol.impression.domain.model.StatutOrdre;
import jakarta.persistence.EntityManager;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class OrdreAdapter implements OrdreRepository {

    private final EntityManager em;
    private final OrdreJpaRepository ordres;
    private final HistoriqueJpaRepository historique;

    OrdreAdapter(EntityManager em, OrdreJpaRepository ordres, HistoriqueJpaRepository historique) {
        this.em = em;
        this.ordres = ordres;
        this.historique = historique;
    }

    @Override
    public void creer(OrdreImpression ordre, ChangementStatut creation) {
        em.persist(new OrdreEntity(ordre));
        em.persist(new HistoriqueEntity(creation));
        em.flush();
    }

    @Override
    public void enregistrer(OrdreImpression ordre, ChangementStatut changement) {
        OrdreEntity e = em.find(OrdreEntity.class, ordre.getId());
        if (e.version != ordre.getVersion()) {
            throw new ObjectOptimisticLockingFailureException(OrdreEntity.class, ordre.getId());
        }
        e.copier(ordre);
        em.persist(new HistoriqueEntity(changement));
        em.flush();
    }

    @Override
    public Optional<OrdreImpression> trouver(UUID id) {
        return ordres.findById(id).map(OrdreEntity::versDomaine);
    }

    @Override
    public boolean existePourLot(UUID lotId) {
        return ordres.existsByLotId(lotId);
    }

    @Override
    public List<OrdreImpression> lister(StatutOrdre statut, UUID etablissementId) {
        return ordres.lister(statut, etablissementId).stream().map(OrdreEntity::versDomaine).toList();
    }

    @Override
    public List<ChangementStatut> historique(UUID ordreId) {
        return historique.findByOrdreIdOrderByDateAscIdAsc(ordreId).stream().map(HistoriqueEntity::versDomaine).toList();
    }
}
