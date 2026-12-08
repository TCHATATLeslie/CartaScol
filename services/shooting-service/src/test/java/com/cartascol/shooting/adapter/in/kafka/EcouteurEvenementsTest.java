package com.cartascol.shooting.adapter.in.kafka;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoChargee;
import com.cartascol.events.PhotoTraitee;
import com.cartascol.shooting.application.port.in.RecevoirEvenementsUseCase;
import com.cartascol.shooting.domain.exception.TransitionInterditeException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EcouteurEvenementsTest {

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RecevoirEvenementsUseCase useCase = mock(RecevoirEvenementsUseCase.class);
    private final EcouteurEvenements ecouteur = new EcouteurEvenements(useCase, json);

    private String enJson(Evenement<?> evenement) throws Exception {
        return json.writeValueAsString(evenement);
    }

    @Test
    void transmetElevesImportesAvecSonEventId() throws Exception {
        var payload = new ElevesImportes(UUID.randomUUID(), UUID.randomUUID(),
                List.of(new ElevesImportes.EleveImporte(UUID.randomUUID(), UUID.randomUUID(), "M1", "Fokou", "Jean")));
        var evenement = Evenement.nouveau("eleves.importes", payload.importId(), payload);

        ecouteur.elevesImportes(enJson(evenement));

        verify(useCase).elevesImportes(evenement.eventId(), payload);
    }

    @Test
    void transmetPhotoChargeeEtPhotoTraitee() throws Exception {
        var chargee = new PhotoChargee(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "brutes/a.jpg");
        var traitee = new PhotoTraitee(chargee.imageId(), chargee.eleveId(), true, "traitees/a.jpg", 0.9, null);
        var e1 = Evenement.nouveau("photo.chargee", null, chargee);
        var e2 = Evenement.nouveau("photo.traitee", null, traitee);

        ecouteur.photoChargee(enJson(e1));
        ecouteur.photoTraitee(enJson(e2));

        verify(useCase).photoChargee(e1.eventId(), chargee);
        verify(useCase).photoTraitee(e2.eventId(), traitee);
    }

    @Test
    void ignoreUnMessageIllisible() {
        assertThatCode(() -> ecouteur.photoChargee("pas du json")).doesNotThrowAnyException();
        assertThatCode(() -> ecouteur.photoChargee("{\"type\":\"photo.chargee\"}")).doesNotThrowAnyException();
        verifyNoInteractions(useCase);
    }

    @Test
    void ignoreUnEvenementContraireAuxReglesMetier() throws Exception {
        var chargee = new PhotoChargee(UUID.randomUUID(), UUID.randomUUID(), null, "k");
        doThrow(new TransitionInterditeException("déjà validée")).when(useCase).photoChargee(any(), eq(chargee));

        assertThatCode(() -> ecouteur.photoChargee(enJson(Evenement.nouveau("photo.chargee", null, chargee))))
                .doesNotThrowAnyException();
    }

    @Test
    void laisseRemonterUnePanneTechniquePourQueKafkaReessaie() throws Exception {
        var chargee = new PhotoChargee(UUID.randomUUID(), UUID.randomUUID(), null, "k");
        doThrow(new IllegalStateException("base indisponible")).when(useCase).photoChargee(any(), any());
        String message = enJson(Evenement.nouveau("photo.chargee", null, chargee));

        assertThatThrownBy(() -> ecouteur.photoChargee(message)).isInstanceOf(IllegalStateException.class);
    }
}
