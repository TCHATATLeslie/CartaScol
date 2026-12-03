package com.cartascol.impression.config;

import com.cartascol.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crée au démarrage le topic écouté s'il n'existe pas encore. */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic topicLotGenere() {
        return TopicBuilder.name(Topics.LOT_GENERE).partitions(3).replicas(1).build();
    }
}
