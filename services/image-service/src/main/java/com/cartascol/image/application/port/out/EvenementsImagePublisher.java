package com.cartascol.image.application.port.out;

import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;

/** Prévient shooting-service de l'avancement de la photo (Kafka). */
public interface EvenementsImagePublisher {

    void photoChargee(PhotoChargee payload);

    void photoTraitee(PhotoTraitee payload);
}
