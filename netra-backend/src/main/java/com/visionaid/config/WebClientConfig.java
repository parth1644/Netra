package com.visionaid.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Provides a shared {@link WebClient.Builder} bean used by
 * {@link com.visionaid.service.DetectionService} to proxy requests to the
 * Python FastAPI AI engine.
 */
@Configuration
public class WebClientConfig {

    /**
     * Exposes a pre-configured {@link WebClient.Builder}.
     * The base URL is injected per-use-site from {@code application.properties}.
     *
     * @return a reusable {@link WebClient.Builder}
     */
    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
