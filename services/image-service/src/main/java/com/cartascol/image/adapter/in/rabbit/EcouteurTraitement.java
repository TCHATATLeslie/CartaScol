package com.cartascol.image.adapter.in.rabbit;

import com.cartascol.image.application.port.in.TraiterPhotoUseCase;
import com.cartascol.image.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Consomme la file image.traitement. Si le traitement lève une exception, RabbitMQ réessaie
 * (3 essais, voir config-repo) puis envoie le message dans image.traitement.dlq.
 */
@Component
class EcouteurTraitement {

    private static final Logger LOG = LoggerFactory.getLogger(EcouteurTraitement.class);

    private final TraiterPhotoUseCase useCase;

    EcouteurTraitement(TraiterPhotoUseCase useCase) {
        this.useCase = useCase;
    }

    @RabbitListener(queues = RabbitConfig.FILE_TRAITEMENT)
    void traiter(String message) {
        UUID imageId;
        try {
            imageId = UUID.fromString(message.strip());
        } catch (IllegalArgumentException e) {
            LOG.error("message illisible dans {}, ignoré : {}", RabbitConfig.FILE_TRAITEMENT, message);
            return;
        }
        useCase.traiter(imageId);
    }
}
