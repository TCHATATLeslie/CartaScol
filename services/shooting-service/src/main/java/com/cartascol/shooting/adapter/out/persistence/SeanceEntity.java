package com.cartascol.shooting.adapter.out.persistence;

import com.cartascol.shooting.domain.model.StatutSeance;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "seance")
class SeanceEntity {

    @Id
    UUID id;

    @Column(name = "etablissement_id", nullable = false)
    UUID etablissementId;

    @Column(name = "classe_id", nullable = false)
    UUID classeId;

    @Column(name = "photographe_id", nullable = false)
    UUID photographeId;

    @Column(name = "date_prevue", nullable = false)
    LocalDate datePrevue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    StatutSeance statut;

    @Column(name = "cree_le", nullable = false)
    Instant creeLe;

    protected SeanceEntity() {
    }

    SeanceEntity(UUID id, UUID etablissementId, UUID classeId, UUID photographeId, LocalDate datePrevue,
                 StatutSeance statut) {
        this.id = id;
        this.etablissementId = etablissementId;
        this.classeId = classeId;
        this.photographeId = photographeId;
        this.datePrevue = datePrevue;
        this.statut = statut;
        this.creeLe = Instant.now();
    }
}
