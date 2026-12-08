package com.cartascol.image.adapter.in.rabbit;

import com.cartascol.image.application.port.in.TraiterPhotoUseCase;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EcouteurTraitementTest {

    private final TraiterPhotoUseCase useCase = mock(TraiterPhotoUseCase.class);
    private final EcouteurTraitement ecouteur = new EcouteurTraitement(useCase);

    @Test
    void lanceLeTraitementDeLImage() {
        UUID image = UUID.randomUUID();

        ecouteur.traiter(" " + image + "\n");

        verify(useCase).traiter(image);
    }

    @Test
    void ignoreUnMessageQuiNEstPasUnIdentifiant() {
        ecouteur.traiter("bonjour");

        verifyNoInteractions(useCase);
    }
}
