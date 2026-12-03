package com.cartascol.impression.adapter.in.kafka;

import com.cartascol.events.Evenement;
import com.cartascol.events.LotGenere;
import com.cartascol.impression.application.port.in.RecevoirLotGenereUseCase;
import com.cartascol.impression.domain.exception.DonneeInvalideException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EcouteurLotGenereTest {

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RecevoirLotGenereUseCase useCase = mock(RecevoirLotGenereUseCase.class);
    private final EcouteurLotGenere ecouteur = new EcouteurLotGenere(useCase, json);

    private String message(LotGenere payload) throws Exception {
        return json.writeValueAsString(Evenement.nouveau("lot.genere", payload.lotId(), payload));
    }

    @Test
    void transmetLeLotGenere() throws Exception {
        var payload = new LotGenere(UUID.randomUUID(), UUID.randomUUID(), 30, "PDF", "k");
        var e = Evenement.nouveau("lot.genere", payload.lotId(), payload);

        ecouteur.lotGenere(json.writeValueAsString(e));

        verify(useCase).lotGenere(e.eventId(), payload);
    }

    @Test
    void ignoreUnMessageIllisibleOuIncomplet() throws Exception {
        ecouteur.lotGenere("pas du json");
        verifyNoInteractions(useCase);

        doThrow(new DonneeInvalideException("nbCartes", "vide")).when(useCase).lotGenere(any(), any());
        String vide = message(new LotGenere(UUID.randomUUID(), UUID.randomUUID(), 0, "PDF", "k"));
        assertThatCode(() -> ecouteur.lotGenere(vide)).doesNotThrowAnyException();
    }

    @Test
    void laisseRemonterUnePanneTechnique() throws Exception {
        doThrow(new IllegalStateException("base indisponible")).when(useCase).lotGenere(any(), any());
        String m = message(new LotGenere(UUID.randomUUID(), UUID.randomUUID(), 3, "PDF", "k"));

        assertThatThrownBy(() -> ecouteur.lotGenere(m)).isInstanceOf(IllegalStateException.class);
    }
}
