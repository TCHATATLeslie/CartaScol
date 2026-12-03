package com.cartascol.etablissement.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** L'horloge est injectée pour pouvoir fixer la date dans les tests (année scolaire). */
@Configuration
public class HorlogeConfig {

    @Bean
    Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
