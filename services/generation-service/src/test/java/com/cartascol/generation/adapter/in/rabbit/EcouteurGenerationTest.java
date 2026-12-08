package com.cartascol.generation.adapter.in.rabbit;

import com.cartascol.generation.application.port.in.GenererLotUseCase;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class EcouteurGenerationTest {

    private final GenererLotUseCase useCase = mock(GenererLotUseCase.class);
    private final EcouteurGeneration ecouteur = new EcouteurGeneration(useCase);

    @Test
    void lanceLaGenerationDuLot() {
        UUID lot = UUID.randomUUID();

        ecouteur.generer(lot + "\n");

        verify(useCase).generer(lot);
    }

    @Test
    void ignoreUnMessageQuiNEstPasUnIdentifiant() {
        ecouteur.generer("bonjour");

        verifyNoInteractions(useCase);
    }
}
