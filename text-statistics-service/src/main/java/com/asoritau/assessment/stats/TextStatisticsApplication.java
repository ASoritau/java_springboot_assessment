package com.asoritau.assessment.stats;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TextStatisticsApplication {

    public static void main(String[] args) {
        SpringApplication.run(TextStatisticsApplication.class, args);
    }

    /** Injected into the registry so time-window behaviour can be tested with a fixed clock. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
