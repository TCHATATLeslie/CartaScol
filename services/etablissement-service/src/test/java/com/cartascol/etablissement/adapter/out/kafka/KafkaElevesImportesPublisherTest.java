package com.cartascol.etablissement.adapter.out.kafka;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.Topics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KafkaElevesImportesPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private final KafkaElevesImportesPublisher publisher = new KafkaElevesImportesPublisher(kafka);

    @Test
    void envoieLEvenementSurLeTopicAvecLEtablissementCommeCle() {
        UUID importId = UUID.randomUUID();
        UUID etablissementId = UUID.randomUUID();
        var payload = new ElevesImportes(importId, etablissementId,
                List.of(new ElevesImportes.EleveImporte(UUID.randomUUID(), UUID.randomUUID(), "M1", "Fokou", "Jean")));

        publisher.publier(payload);

        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(kafka).send(eq(Topics.ELEVES_IMPORTES), eq(etablissementId.toString()), message.capture());
        Evenement<?> evenement = (Evenement<?>) message.getValue();
        assertThat(evenement.type()).isEqualTo("eleves.importes");
        assertThat(evenement.correlationId()).isEqualTo(importId);
        assertThat(evenement.payload()).isEqualTo(payload);
    }
}
