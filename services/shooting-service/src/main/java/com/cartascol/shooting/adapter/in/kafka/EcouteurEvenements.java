package com.cartascol.shooting.adapter.in.kafka;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.events.Topics;
import com.cartascol.shooting.application.port.in.RecevoirEvenementsUseCase;
import com.cartascol.shooting.domain.exception.DonneeInvalideException;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;
import java.util.UUID;

/**
 * Reçoit les événements des autres services (texte JSON) et les passe au cas d'usage.
 * Un message illisible ou contraire aux règles métier est journalisé puis ignoré :
 * le relire ne changerait rien. Une panne de base, elle, remonte et Kafka réessaie.
 */
@Component
class EcouteurEvenements {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurEvenements.class);

    private final RecevoirEvenementsUseCase useCase;
    private final ObjectMapper json;

    EcouteurEvenements(RecevoirEvenementsUseCase useCase, ObjectMapper json) {
        this.useCase = useCase;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ELEVES_IMPORTES, groupId = "shooting-service")
    void elevesImportes(String message) {
        traiter(message, new TypeReference<Evenement<ElevesImportes>>() { }, useCase::elevesImportes);
    }

    @KafkaListener(topics = Topics.PHOTO_CHARGEE, groupId = "shooting-service")
    void photoChargee(String message) {
        traiter(message, new TypeReference<Evenement<PhotoChargee>>() { }, useCase::photoChargee);
    }

    @KafkaListener(topics = Topics.PHOTO_TRAITEE, groupId = "shooting-service")
    void photoTraitee(String message) {
        traiter(message, new TypeReference<Evenement<PhotoTraitee>>() { }, useCase::photoTraitee);
    }

    private <T> void traiter(String message, TypeReference<Evenement<T>> type, BiConsumer<UUID, T> action) {
        Evenement<T> evenement;
        try {
            evenement = json.readValue(message, type);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            LOG.error("message Kafka illisible, ignoré : {}", e.getMessage());
            return;
        }
        try {
            action.accept(evenement.eventId(), evenement.payload());
        } catch (DonneeInvalideException | TransitionInterditeException e) {
            LOG.warn("événement {} ({}) ignoré : {}", evenement.eventId(), evenement.type(), e.getMessage());
        }
    }
}
