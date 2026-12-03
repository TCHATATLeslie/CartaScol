package com.cartascol.etablissement.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "import_erreur")
class ImportErreurEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "num_ligne", nullable = false)
    int numLigne;

    String champ;

    @Column(nullable = false)
    String message;

    protected ImportErreurEntity() {
    }

    ImportErreurEntity(int numLigne, String champ, String message) {
        this.numLigne = numLigne;
        this.champ = champ;
        this.message = message;
    }
}
