package com.cartascol.shooting.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoValidee;
import com.cartascol.events.Topics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KafkaPhotoValideePublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private final KafkaPhotoValideePublisher publisher = new KafkaPhotoValideePublisher(kafka);

    @Test
    void envoieLEvenementSurLeTopicAvecLEleveCommeCle() {
        UUID eleve = UUID.randomUUID();
        var payload = new PhotoValidee(eleve, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        publisher.publier(payload);

        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(kafka).send(eq(Topics.PHOTO_VALIDEE), eq(eleve.toString()), message.capture());
        Evenement<?> evenement = (Evenement<?>) message.getValue();
        assertThat(evenement.type()).isEqualTo("photo.validee");
        assertThat(evenement.correlationId()).isEqualTo(eleve);
        assertThat(evenement.payload()).isEqualTo(payload);
    }
}
