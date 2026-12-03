package com.cartascol.shooting.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoValidee;
import com.cartascol.events.Topics;
import com.cartascol.shooting.application.port.out.PhotoValideePublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie photo.validee dans l'enveloppe commune Evenement.
 * La clé du message est l'id de l'élève : tous les messages d'un élève restent dans l'ordre.
 */
@Component
class KafkaPhotoValideePublisher implements PhotoValideePublisher {

    private final KafkaTemplate<String, Object> kafka;

    KafkaPhotoValideePublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void publier(PhotoValidee payload) {
        var evenement = Evenement.nouveau(Topics.PHOTO_VALIDEE, payload.eleveId(), payload);
        kafka.send(Topics.PHOTO_VALIDEE, payload.eleveId().toString(), evenement);
    }
}
