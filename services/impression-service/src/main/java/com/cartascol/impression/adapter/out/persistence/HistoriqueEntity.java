package com.cartascol.impression.adapter.out.persistence;

import com.cartascol.impression.domain.model.ChangementStatut;
import com.cartascol.impression.domain.model.StatutOrdre;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "historique_statut")
class HistoriqueEntity {

    /** BIGSERIAL : numéro attribué par PostgreSQL. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "ordre_id", nullable = false)
    UUID ordreId;

    @Enumerated(EnumType.STRING)
    StatutOrdre ancien;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutOrdre nouveau;

    @Column(nullable = false)
    UUID auteur;

    @Column(nullable = false)
    Instant date;

    String commentaire;

    protected HistoriqueEntity() {
    }

    HistoriqueEntity(ChangementStatut c) {
        this.ordreId = c.ordreId();
        this.ancien = c.ancien();
        this.nouveau = c.nouveau();
        this.auteur = c.auteur();
        this.date = c.date();
        this.commentaire = c.commentaire();
    }

    ChangementStatut versDomaine() {
        return new ChangementStatut(ordreId, ancien, nouveau, auteur, date, commentaire);
    }
}
