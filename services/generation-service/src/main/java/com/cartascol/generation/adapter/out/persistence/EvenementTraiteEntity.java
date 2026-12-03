package com.cartascol.generation.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "evenement_traite")
class EvenementTraiteEntity {

    @Id
    @Column(name = "event_id")
    UUID eventId;

    @Column(nullable = false)
    String type;

    @Column(name = "traite_le", nullable = false)
    Instant traiteLe;

    protected EvenementTraiteEntity() {
    }

    EvenementTraiteEntity(UUID eventId, String type) {
        this.eventId = eventId;
        this.type = type;
        this.traiteLe = Instant.now();
    }
}
