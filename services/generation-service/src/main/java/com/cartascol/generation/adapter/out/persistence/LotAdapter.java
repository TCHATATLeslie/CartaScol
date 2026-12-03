package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.application.port.out.LotRepository;
import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.Lot;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Chaque méthode valide sa propre transaction : la progression est visible pendant la génération. */
@Component
class LotAdapter implements LotRepository {

    private final EntityManager em;
    private final LotJpaRepository lots;
    private final CarteJpaRepository cartes;

    LotAdapter(EntityManager em, LotJpaRepository lots, CarteJpaRepository cartes) {
        this.em = em;
        this.lots = lots;
        this.cartes = cartes;
    }

    @Override
    @Transactional
    public void creer(Lot lot, List<Carte> liste) {
        em.persist(new LotEntity(lot));
        liste.forEach(c -> em.persist(new CarteEntity(c)));
    }

    @Override
    @Transactional
    public void enregistrer(Lot lot) {
        LotEntity e = em.find(LotEntity.class, lot.getId());
        e.copier(lot);
    }

    @Override
    @Transactional
    public void enregistrerAvancement(Lot lot, Carte carte) {
        enregistrer(lot);
        cartes.changerStatut(carte.getId(), carte.getStatut());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Lot> trouver(UUID id) {
        return lots.findById(id).map(LotEntity::versDomaine);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Lot> deLEtablissement(UUID etablissementId) {
        return lots.findByEtablissementIdOrderByCreeLeDesc(etablissementId).stream().map(LotEntity::versDomaine).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Carte> cartes(UUID lotId) {
        return cartes.findByLotIdOrderByNomCompletAscMatriculeAsc(lotId).stream().map(CarteEntity::versDomaine).toList();
    }
}
