package com.cartascol.generation.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.LotGenere;
import com.cartascol.events.Topics;
import com.cartascol.generation.application.port.out.LotGenerePublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publie lot.genere ; clé = établissement, corrélation = lot. */
@Component
class KafkaLotGenerePublisher implements LotGenerePublisher {

    private final KafkaTemplate<String, Object> kafka;

    KafkaLotGenerePublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void publier(LotGenere payload) {
        kafka.send(Topics.LOT_GENERE, payload.etablissementId().toString(),
                Evenement.nouveau(Topics.LOT_GENERE, payload.lotId(), payload));
    }
}
