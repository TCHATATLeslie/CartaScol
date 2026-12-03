package com.cartascol.etablissement.adapter.out.kafka;

import com.cartascol.etablissement.application.port.out.ElevesImportesPublisher;
import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.Topics;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publie eleves.importes dans l'enveloppe commune Evenement.
 * La clé du message est l'id de l'établissement : tous ses messages vont dans la même partition, donc dans l'ordre.
 */
@Component
class KafkaElevesImportesPublisher implements ElevesImportesPublisher {

    private final KafkaTemplate<String, Object> kafka;

    KafkaElevesImportesPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void publier(ElevesImportes payload) {
        var evenement = Evenement.nouveau(Topics.ELEVES_IMPORTES, payload.importId(), payload);
        kafka.send(Topics.ELEVES_IMPORTES, payload.etablissementId().toString(), evenement);
    }
}
