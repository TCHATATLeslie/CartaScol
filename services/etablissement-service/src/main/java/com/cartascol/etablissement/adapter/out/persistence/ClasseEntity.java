package com.cartascol.etablissement.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "classe")
class ClasseEntity {

    @Id
    UUID id;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(nullable = false)
    String libelle;

    @Column(nullable = false)
    String niveau;

    @Column(name = "annee_scolaire", nullable = false)
    String anneeScolaire;

    protected ClasseEntity() {
    }

    ClasseEntity(UUID id, UUID etablissementId, String libelle, String niveau, String anneeScolaire) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.libelle = libelle;
        this.niveau = niveau;
        this.anneeScolaire = anneeScolaire;
    }
}
