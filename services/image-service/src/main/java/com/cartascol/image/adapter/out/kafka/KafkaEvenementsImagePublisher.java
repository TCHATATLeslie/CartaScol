package com.cartascol.image.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.events.Topics;
import com.cartascol.image.application.port.out.EvenementsImagePublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie photo.chargee et photo.traitee dans l'enveloppe commune Evenement.
 * La clé du message est l'id de l'élève ; la corrélation est l'id de l'image, pour suivre une photo de bout en bout.
 */
@Component
class KafkaEvenementsImagePublisher implements EvenementsImagePublisher {

    private final KafkaTemplate<String, Object> kafka;

    KafkaEvenementsImagePublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void photoChargee(PhotoChargee payload) {
        kafka.send(Topics.PHOTO_CHARGEE, payload.eleveId().toString(),
                Evenement.nouveau(Topics.PHOTO_CHARGEE, payload.imageId(), payload));
    }

    @Override
    public void photoTraitee(PhotoTraitee payload) {
        kafka.send(Topics.PHOTO_TRAITEE, payload.eleveId().toString(),
                Evenement.nouveau(Topics.PHOTO_TRAITEE, payload.imageId(), payload));
    }
}
