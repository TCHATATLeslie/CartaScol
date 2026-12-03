package com.cartascol.etablissement.adapter.out.persistence;

import com.cartascol.etablissement.application.port.out.EtablissementRepository;
import com.cartascol.etablissement.domain.model.Etablissement;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Adaptateur PostgreSQL des établissements.
 * Les insertions passent par persist() : l'identifiant vient du domaine, save() ferait un SELECT avant l'INSERT.
 */
@Component
class EtablissementAdapter implements EtablissementRepository {

    private final EntityManager em;
    private final EtablissementJpaRepository jpa;

    EtablissementAdapter(EntityManager em, EtablissementJpaRepository jpa) {
        this.em = em;
        this.jpa = jpa;
    }

    @Override
    public void enregistrer(Etablissement e) {
        em.persist(new EtablissementEntity(e.getId(), e.getNom(), e.getCodeUai(), e.getAdresse()));
    }

    @Override
    public boolean existe(UUID id) {
        return jpa.existsById(id);
    }

    @Override
    public boolean existeAvecCodeUai(String codeUai) {
        return jpa.existsByCodeUai(codeUai);
    }

    @Override
    public List<Etablissement> lister() {
        return jpa.findAll(Sort.by("nom")).stream()
                .map(e -> Etablissement.reconstituer(e.id, e.nom, e.codeUai, e.adresse))
                .toList();
    }
}
