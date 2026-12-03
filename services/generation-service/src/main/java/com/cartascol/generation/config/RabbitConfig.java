package com.cartascol.generation.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** File RabbitMQ de génération des lots (la « file génération batch »), créée au démarrage si besoin. */
@Configuration
public class RabbitConfig {

    public static final String FILE_GENERATION = "generation.lot";
    public static final String FILE_ECHECS = "generation.lot.dlq";

    @Bean
    Queue fileGeneration() {
        return QueueBuilder.durable(FILE_GENERATION)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILE_ECHECS)
                .build();
    }

    @Bean
    Queue fileEchecs() {
        return QueueBuilder.durable(FILE_ECHECS).build();
    }
}
