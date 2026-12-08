package com.cartascol.image.config;

import com.cartascol.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crée au démarrage les topics publiés par ce service s'ils n'existent pas encore. */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic topicPhotoChargee() {
        return TopicBuilder.name(Topics.PHOTO_CHARGEE).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic topicPhotoTraitee() {
        return TopicBuilder.name(Topics.PHOTO_TRAITEE).partitions(3).replicas(1).build();
    }
}
