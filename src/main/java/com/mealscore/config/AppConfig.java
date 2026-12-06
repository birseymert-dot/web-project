package com.mealscore.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    /**
     * All "today" calculations use this clock (cafeteria time zone), so the server time zone does not matter
     * and tests can replace it with a fixed clock.
     */
    @Bean
    public Clock clock(@Value("${app.timezone:Europe/Istanbul}") String timezone) {
        return Clock.system(ZoneId.of(timezone));
    }
}
