package com.silkywhisper;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Main application class for Silky Whisper Shop
 * High-SEO, legally compliant e-commerce platform for adult toys/lingerie in Ontario, Canada
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableCaching
@EnableAsync
@EnableTransactionManagement
public class SilkyWhisperShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(SilkyWhisperShopApplication.class, args);
    }
}