package com.cartascol.impression.adapter.in.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.LotGenere;
import com.cartascol.events.Topics;
import com.cartascol.impression.application.port.in.RecevoirLotGenereUseCase;
import com.cartascol.impression.domain.exception.DonneeInvalideException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Reçoit lot.genere (texte JSON) et crée l'ordre d'impression.
 * Un message illisible ou incomplet est journalisé puis ignoré ; une panne de base remonte et Kafka réessaie.
 */
@Component
class EcouteurLotGenere {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurLotGenere.class);

    private final RecevoirLotGenereUseCase useCase;
    private final ObjectMapper json;

    EcouteurLotGenere(RecevoirLotGenereUseCase useCase, ObjectMapper json) {
        this.useCase = useCase;
        this.json = json;
    }

    @KafkaListener(topics = Topics.LOT_GENERE, groupId = "impression-service")
    void lotGenere(String message) {
        Evenement<LotGenere> evenement;
        try {
            evenement = json.readValue(message, new TypeReference<Evenement<LotGenere>>() { });
        } catch (JsonProcessingException | IllegalArgumentException e) {
            LOG.error("message Kafka illisible, ignoré : {}", e.getMessage());
            return;
        }
        try {
            useCase.lotGenere(evenement.eventId(), evenement.payload());
        } catch (DonneeInvalideException e) {
            LOG.warn("lot.genere {} ignoré : {}", evenement.eventId(), e.getMessage());
        }
    }
}
