package com.cartascol.image.adapter.out.rabbit;

import com.cartascol.image.application.port.out.FileTraitement;
import com.cartascol.image.config.RabbitConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Dépose l'id de l'image dans la file image.traitement (le message ne contient que l'id). */
@Component
class RabbitFileTraitement implements FileTraitement {

    private final RabbitTemplate rabbit;

    RabbitFileTraitement(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void demander(UUID imageId) {
        rabbit.convertAndSend("", RabbitConfig.FILE_TRAITEMENT, imageId.toString());
    }
}
