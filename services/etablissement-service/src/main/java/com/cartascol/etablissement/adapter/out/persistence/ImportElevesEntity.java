package com.cartascol.etablissement.adapter.out.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "import_eleves")
class ImportElevesEntity {

    @Id
    UUID id;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(nullable = false)
    String fichier;

    @Column(name = "nb_lignes", nullable = false)
    int nbLignes;

    @Column(name = "nb_erreurs", nullable = false)
    int nbErreurs;

    @Column(nullable = false)
    String statut;

    @Column(name = "cree_le", nullable = false)
    Instant creeLe;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "import_id", nullable = false)
    @OrderBy("numLigne")
    List<ImportErreurEntity> erreurs = new ArrayList<>();

    protected ImportElevesEntity() {
    }

    ImportElevesEntity(UUID id, UUID etablissementId, String fichier, int nbLignes, int nbErreurs, String statut,
                       Instant creeLe) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.fichier = fichier;
        this.nbLignes = nbLignes;
        this.nbErreurs = nbErreurs;
        this.statut = statut;
        this.creeLe = creeLe;
    }
}
