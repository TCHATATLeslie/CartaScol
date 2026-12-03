package com.cartascol.generation.application.port.out;

import java.util.UUID;

/** Mémoire des événements Kafka déjà traités (table evenement_traite), pour l'idempotence. */
public interface EvenementsTraites {

    boolean dejaTraite(UUID eventId);

    void marquer(UUID eventId, String type);
}
