package com.cartascol.generation.adapter.in.rabbit;

import com.cartascol.generation.application.port.in.GenererLotUseCase;
import com.cartascol.generation.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Consomme la file generation.lot : 3 essais (voir config-repo), puis generation.lot.dlq. */
@Component
class EcouteurGeneration {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurGeneration.class);

    private final GenererLotUseCase useCase;

    EcouteurGeneration(GenererLotUseCase useCase) {
        this.useCase = useCase;
    }

    @RabbitListener(queues = RabbitConfig.FILE_GENERATION)
    void generer(String message) {
        UUID lotId;
        try {
            lotId = UUID.fromString(message.strip());
        } catch (IllegalArgumentException e) {
            LOG.error("message illisible dans {}, ignoré : {}", RabbitConfig.FILE_GENERATION, message);
            return;
        }
        useCase.generer(lotId);
    }
}
