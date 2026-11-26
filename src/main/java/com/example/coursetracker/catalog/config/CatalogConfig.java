package com.example.coursetracker.catalog.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class CatalogConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** RestClient в catalog ходит ТОЛЬКО в provider (внутренний URL из docker-compose). */
    @Bean
    public RestClient providerRestClient(RestClient.Builder builder,
                                         @Value("${app.provider-url:http://localhost:8082}") String providerUrl) {
        return builder.baseUrl(providerUrl).build();
    }
}
