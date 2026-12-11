package com.asoritau.assessment.processing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class TextProcessingApplication {

    public static void main(String[] args) {
        SpringApplication.run(TextProcessingApplication.class, args);
    }
}
