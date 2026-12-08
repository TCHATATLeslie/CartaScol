package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.domain.model.Carte;
import com.cartascol.generation.domain.model.StatutCarte;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "carte")
class CarteEntity {

    @Id
    UUID id;

    @Column(name = "lot_id", nullable = false)
    UUID lotId;

    @Column(name = "eleve_id", nullable = false)
    UUID eleveId;

    @Column(name = "etablissement_id")
    UUID etablissementId;

    @Column(name = "image_id")
    UUID imageId;

    @Column(name = "nom_complet", nullable = false)
    String nomComplet;

    @Column(nullable = false)
    String matricule;

    @Column(name = "annee_scolaire", nullable = false)
    String anneeScolaire;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutCarte statut;

    protected CarteEntity() {
    }

    CarteEntity(Carte c) {
        this.id = c.getId();
        this.lotId = c.getLotId();
        this.eleveId = c.getEleveId();
        this.etablissementId = c.getEtablissementId();
        this.imageId = c.getImageId();
        this.nomComplet = c.getNomComplet();
        this.matricule = c.getMatricule();
        this.anneeScolaire = c.getAnneeScolaire();
        this.statut = c.getStatut();
    }

    Carte versDomaine() {
        return Carte.reconstituer(id, lotId, eleveId, etablissementId, imageId, nomComplet, matricule, anneeScolaire,
                statut);
    }
}
