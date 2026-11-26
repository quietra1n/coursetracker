package com.example.coursetracker.provider.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class ProviderConfig {

    @Bean
    public RestClient externalRestClient(RestClient.Builder builder,
                                         @Value("${app.external.timeout-ms:3500}") long timeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) timeoutMs);
        factory.setReadTimeout((int) timeoutMs);
        return builder.requestFactory(factory).build();
    }

    /** Часы в бине: тесты подменяют их фиксированным временем. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public Counter sourceRequests(MeterRegistry registry) {
        return Counter.builder("pt.source.requests")
                .description("Запросы provider к внешним платформам")
                .register(registry);
    }
}
