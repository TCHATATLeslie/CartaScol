package com.cartascol.shooting.application.port.in;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;

import java.util.UUID;

/** Réactions aux événements Kafka des autres services. Un même eventId n'est traité qu'une fois. */
public interface RecevoirEvenementsUseCase {

    void elevesImportes(UUID eventId, ElevesImportes payload);

    void photoChargee(UUID eventId, PhotoChargee payload);

    void photoTraitee(UUID eventId, PhotoTraitee payload);
}
