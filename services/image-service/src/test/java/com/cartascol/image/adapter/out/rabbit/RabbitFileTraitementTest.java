package com.cartascol.image.adapter.out.rabbit;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitFileTraitementTest {

    @Test
    void deposeLIdDeLImageDansLaFileDeTraitement() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        UUID image = UUID.randomUUID();

        new RabbitFileTraitement(rabbit).demander(image);

        verify(rabbit).convertAndSend("", "image.traitement", image.toString());
    }
}
