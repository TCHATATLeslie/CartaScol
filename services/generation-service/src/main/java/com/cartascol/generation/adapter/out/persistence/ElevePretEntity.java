package com.cartascol.generation.adapter.out.persistence;

import com.cartascol.generation.domain.model.EleveAvecPhoto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "eleve_pret")
class ElevePretEntity {

    @Id
    @Column(name = "eleve_id")
    UUID eleveId;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(name = "classe_id", nullable = false)
    UUID classeId;

    @Column(nullable = false)
    String matricule;

    @Column(nullable = false)
    String nom;

    @Column(nullable = false)
    String prenom;

    @Column(name = "image_traitee_id")
    UUID imageTraiteeId;

    @Column(name = "modifie_le", nullable = false)
    Instant modifieLe;

    protected ElevePretEntity() {
    }

    ElevePretEntity(UUID eleveId, UUID etablissementId, UUID classeId, String matricule, String nom, String prenom) {
        this.eleveId = eleveId;
        this.etablissementId = etablissementId;
        this.classeId = classeId;
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.modifieLe = Instant.now();
    }

    EleveAvecPhoto versDomaine() {
        return new EleveAvecPhoto(eleveId, etablissementId, classeId, matricule, nom, prenom, imageTraiteeId);
    }
}
