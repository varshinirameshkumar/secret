package com.vault;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class WhisperVaultApplication {
    public static void main(String[] args) {
        SpringApplication.run(WhisperVaultApplication.class, args);
    }
}
