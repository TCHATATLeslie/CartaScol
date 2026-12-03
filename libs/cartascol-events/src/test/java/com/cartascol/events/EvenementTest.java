package com.cartascol.events;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvenementTest {

    @Test
    void nouveau_genereUnIdentifiantEtUneDate() {
        var payload = new LotGenere(UUID.randomUUID(), UUID.randomUUID(), 312, "PDF", "cartes/x/lot.pdf");

        var evenement = Evenement.nouveau(Topics.LOT_GENERE, null, payload);

        assertThat(evenement.eventId()).isNotNull();
        assertThat(evenement.occurredAt()).isNotNull();
        assertThat(evenement.version()).isEqualTo(1);
        assertThat(evenement.type()).isEqualTo("lot.genere");
        assertThat(evenement.payload()).isEqualTo(payload);
    }

    @Test
    void refuseUnPayloadAbsent() {
        assertThatThrownBy(() -> new Evenement<>(UUID.randomUUID(), "x", 1, Instant.now(), null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("payload");
    }

    @Test
    void refuseUneVersionInvalide() {
        assertThatThrownBy(() -> new Evenement<>(UUID.randomUUID(), "x", 0, Instant.now(), null, "p"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
