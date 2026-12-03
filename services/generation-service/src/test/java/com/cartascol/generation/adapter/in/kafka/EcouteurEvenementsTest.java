package com.cartascol.generation.adapter.in.kafka;

import com.cartascol.events.ElevesImportes;
import com.cartascol.events.Evenement;
import com.cartascol.events.PhotoValidee;
import com.cartascol.generation.application.port.in.MettreAJourElevesUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EcouteurEvenementsTest {

    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private final MettreAJourElevesUseCase useCase = mock(MettreAJourElevesUseCase.class);
    private final EcouteurEvenements ecouteur = new EcouteurEvenements(useCase, json);

    @Test
    void transmetElevesImportes() throws Exception {
        var payload = new ElevesImportes(UUID.randomUUID(), UUID.randomUUID(),
                List.of(new ElevesImportes.EleveImporte(UUID.randomUUID(), UUID.randomUUID(), "M1", "Fokou", "Jean")));
        var e = Evenement.nouveau("eleves.importes", null, payload);

        ecouteur.elevesImportes(json.writeValueAsString(e));

        verify(useCase).elevesImportes(e.eventId(), payload);
    }

    @Test
    void transmetPhotoValidee() throws Exception {
        var payload = new PhotoValidee(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID());
        var e = Evenement.nouveau("photo.validee", null, payload);

        ecouteur.photoValidee(json.writeValueAsString(e));

        verify(useCase).photoValidee(e.eventId(), payload);
    }

    @Test
    void ignoreUnMessageIllisible() {
        ecouteur.photoValidee("pas du json");
        ecouteur.elevesImportes("{\"type\":\"eleves.importes\"}");

        verifyNoInteractions(useCase);
    }
}
