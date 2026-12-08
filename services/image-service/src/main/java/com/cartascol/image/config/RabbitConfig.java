package com.cartascol.image.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Files RabbitMQ du traitement des images, créées au démarrage si besoin. */
@Configuration
public class RabbitConfig {

    public static final String FILE_TRAITEMENT = "image.traitement";
    public static final String FILE_ECHECS = "image.traitement.dlq";

    /** Les messages refusés après tous les essais partent dans la file des échecs (dead letter queue). */
    @Bean
    Queue fileTraitement() {
        return QueueBuilder.durable(FILE_TRAITEMENT)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILE_ECHECS)
                .build();
    }

    @Bean
    Queue fileEchecs() {
        return QueueBuilder.durable(FILE_ECHECS).build();
    }
}
