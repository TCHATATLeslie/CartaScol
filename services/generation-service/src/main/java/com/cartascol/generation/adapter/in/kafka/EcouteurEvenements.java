package com.cartascol.generation.adapter.in.kafka;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoValidee;
import com.cartascol.events.Topics;
import com.cartascol.generation.application.port.in.MettreAJourElevesUseCase;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Reçoit eleves.importes et photo.validee (texte JSON) pour tenir à jour les élèves prêts.
 * Un message illisible est journalisé puis ignoré ; une panne de base remonte et Kafka réessaie.
 */
@Component
class EcouteurEvenements {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurEvenements.class);

    private final MettreAJourElevesUseCase useCase;
    private final ObjectMapper json;

    EcouteurEvenements(MettreAJourElevesUseCase useCase, ObjectMapper json) {
        this.useCase = useCase;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ELEVES_IMPORTES, groupId = "generation-service")
    void elevesImportes(String message) {
        traiter(message, new TypeReference<Evenement<ElevesImportes>>() { }, useCase::elevesImportes);
    }

    @KafkaListener(topics = Topics.PHOTO_VALIDEE, groupId = "generation-service")
    void photoValidee(String message) {
        traiter(message, new TypeReference<Evenement<PhotoValidee>>() { }, useCase::photoValidee);
    }

    private <T> void traiter(String message, TypeReference<Evenement<T>> type, BiConsumer<UUID, T> action) {
        Evenement<T> evenement;
        try {
            evenement = json.readValue(message, type);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            LOG.error("message Kafka illisible, ignoré : {}", e.getMessage());
            return;
        }
        action.accept(evenement.eventId(), evenement.payload());
    }
}
