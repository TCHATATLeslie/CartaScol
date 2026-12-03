package com.cartascol.impression.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** L'horloge est injectée pour pouvoir fixer la date dans les tests. */
@Configuration
public class HorlogeConfig {

    @Bean
    Clock horloge() {
        return Clock.systemDefaultZone();
    }
}
