package com.example.coursetracker.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class GatewayConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** RestClient в gateway ходит ТОЛЬКО в catalog. */
    @Bean
    public RestClient catalogRestClient(RestClient.Builder builder,
                                        @Value("${app.catalog-url:http://localhost:8081}") String catalogUrl) {
        return builder.baseUrl(catalogUrl).build();
    }
}
