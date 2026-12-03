package com.cartascol.etablissement.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "eleve")
class EleveEntity {

    @Id
    UUID id;

    @Column(name = "classe_id", nullable = false)
    UUID classeId;

    @Column(nullable = false, unique = true)
    String matricule;

    @Column(nullable = false)
    String nom;

    @Column(nullable = false)
    String prenom;

    @Column(name = "date_naissance", nullable = false)
    LocalDate dateNaissance;

    @Column(nullable = false, length = 1)
    String sexe;

    protected EleveEntity() {
    }

    EleveEntity(UUID id, UUID classeId, String matricule, String nom, String prenom, LocalDate dateNaissance,
                String sexe) {
        this.id = id;
        this.classeId = classeId;
        this.matricule = matricule;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
    }
}
