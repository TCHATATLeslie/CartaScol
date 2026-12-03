package com.cartascol.etablissement.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "etablissement")
class EtablissementEntity {

    @Id
    UUID id;

    @Column(nullable = false)
    String nom;

    @Column(name = "code_uai", nullable = false, unique = true)
    String codeUai;

    String adresse;

    protected EtablissementEntity() {
    }

    EtablissementEntity(UUID id, String nom, String codeUai, String adresse) {
        this.id = id;
        this.nom = nom;
        this.codeUai = codeUai;
        this.adresse = adresse;
    }
}
