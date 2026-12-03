package com.cartascol.generation.adapter.out.rabbit;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitFileGenerationTest {

    @Test
    void deposeLIdDuLotDansLaFile() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        UUID lot = UUID.randomUUID();

        new RabbitFileGeneration(rabbit).demander(lot);

        verify(rabbit).convertAndSend("", "generation.lot", lot.toString());
    }
}
