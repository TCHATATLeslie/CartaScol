package com.cartascol.generation.adapter.out.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.LotGenere;
import com.cartascol.events.Topics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KafkaLotGenerePublisherTest {

    @Test
    void publieLotGenereAvecLEtablissementCommeCle() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        UUID lot = UUID.randomUUID();
        UUID etab = UUID.randomUUID();
        var payload = new LotGenere(lot, etab, 30, "PDF", lot + "/lot.pdf");

        new KafkaLotGenerePublisher(kafka).publier(payload);

        ArgumentCaptor<Object> message = ArgumentCaptor.forClass(Object.class);
        verify(kafka).send(eq(Topics.LOT_GENERE), eq(etab.toString()), message.capture());
        Evenement<?> e = (Evenement<?>) message.getValue();
        assertThat(e.type()).isEqualTo("lot.genere");
        assertThat(e.correlationId()).isEqualTo(lot);
        assertThat(e.payload()).isEqualTo(payload);
    }
}
