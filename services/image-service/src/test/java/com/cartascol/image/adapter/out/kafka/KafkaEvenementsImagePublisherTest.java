package com.cartascol.image.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.events.Topics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KafkaEvenementsImagePublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private final KafkaEvenementsImagePublisher publisher = new KafkaEvenementsImagePublisher(kafka);
    private final UUID image = UUID.randomUUID();
    private final UUID eleve = UUID.randomUUID();

    private Evenement<?> envoye(String topic) {
        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(kafka).send(eq(topic), eq(eleve.toString()), message.capture());
        return (Evenement<?>) message.getValue();
    }

    @Test
    void publiePhotoChargeeAvecLEleveCommeCle() {
        var payload = new PhotoChargee(image, eleve, null, "a/b/c.jpg");

        publisher.photoChargee(payload);

        Evenement<?> e = envoye(Topics.PHOTO_CHARGEE);
        assertThat(e.type()).isEqualTo("photo.chargee");
        assertThat(e.correlationId()).isEqualTo(image);
        assertThat(e.payload()).isEqualTo(payload);
    }

    @Test
    void publiePhotoTraitee() {
        var payload = new PhotoTraitee(image, eleve, true, "a/b/c.png", 0.9, null);

        publisher.photoTraitee(payload);

        assertThat(envoye(Topics.PHOTO_TRAITEE).payload()).isEqualTo(payload);
    }
}
