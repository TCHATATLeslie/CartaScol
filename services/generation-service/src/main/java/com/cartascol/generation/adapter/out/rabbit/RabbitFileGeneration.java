package com.cartascol.generation.adapter.out.rabbit;

import com.cartascol.generation.application.port.out.FileGeneration;
import com.cartascol.generation.config.RabbitConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Dépose l'id du lot dans la file generation.lot. */
@Component
class RabbitFileGeneration implements FileGeneration {

    private final RabbitTemplate rabbit;

    RabbitFileGeneration(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void demander(UUID lotId) {
        rabbit.convertAndSend("", RabbitConfig.FILE_GENERATION, lotId.toString());
    }
}
