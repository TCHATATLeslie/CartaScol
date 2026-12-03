package com.cartascol.shooting.config;

import com.cartascol.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Crée au démarrage les topics que ce service écoute ou publie s'ils n'existent pas encore. */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic topicPhotoValidee() {
        return TopicBuilder.name(Topics.PHOTO_VALIDEE).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic topicElevesImportes() {
        return TopicBuilder.name(Topics.ELEVES_IMPORTES).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic topicPhotoChargee() {
        return TopicBuilder.name(Topics.PHOTO_CHARGEE).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic topicPhotoTraitee() {
        return TopicBuilder.name(Topics.PHOTO_TRAITEE).partitions(3).replicas(1).build();
    }
}
