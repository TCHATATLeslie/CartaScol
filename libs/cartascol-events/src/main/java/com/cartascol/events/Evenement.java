package com.cartascol.events;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Enveloppe commune à tous les événements Kafka de CartaScol.
 *
 * @param eventId       identifiant unique (sert au dédoublonnage côté consommateur)
 * @param type          nom du topic, ex. "photo.validee"
 * @param version       version du format du payload
 * @param occurredAt    date de l'événement
 * @param correlationId identifiant de la requête d'origine, pour suivre un flux de bout en bout
 * @param payload       contenu métier
 */
public record Evenement<T>(UUID eventId, String type, int version, Instant occurredAt,
                           UUID correlationId, T payload) {

    public Evenement {
        Objects.requireNonNull(eventId, "eventId obligatoire");
        Objects.requireNonNull(type, "type obligatoire");
        Objects.requireNonNull(occurredAt, "occurredAt obligatoire");
        Objects.requireNonNull(payload, "payload obligatoire");
        if (version < 1) {
            throw new IllegalArgumentException("version doit être >= 1");
        }
    }

    public static <T> Evenement<T> nouveau(String type, UUID correlationId, T payload) {
        return new Evenement<>(UUID.randomUUID(), type, 1, Instant.now(), correlationId, payload);
    }
}
