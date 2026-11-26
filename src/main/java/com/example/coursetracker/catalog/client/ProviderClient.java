package com.example.coursetracker.catalog.client;

import com.example.coursetracker.common.ApiError;
import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.ServiceException;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.common.source.CourseSource;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Реальный HTTP-вызов catalog -> provider.-onStatus вытаскивает message из JSON-ошибки. */
@Component
public class ProviderClient implements CourseSource {
    private final RestClient client;
    private final ObjectMapper objectMapper;

    public ProviderClient(RestClient providerRestClient, ObjectMapper objectMapper) {
        this.client = providerRestClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public CourseResponse getCourses(CourseQuery q) {
        try {
            CourseResponse result = client.get()
                    .uri(uri -> uri.path("/internal/courses")
                            .queryParamIfPresent("topic", Optional.ofNullable(q.topic()))
                            .queryParamIfPresent("level", Optional.ofNullable(q.level()))
                            .queryParamIfPresent("platform", Optional.ofNullable(q.platform()))
                            .queryParamIfPresent("maxPrice", Optional.ofNullable(q.maxPrice()))
                            .queryParamIfPresent("language", Optional.ofNullable(q.language()))
                            .queryParamIfPresent("certificate", Optional.ofNullable(q.certificate()))
                            .queryParam("realOnly", q.realOnly())
                            .queryParam("limit", q.limit())
                            .build())
                    .retrieve()
                    .onStatus(status -> status.isError(), (request, failure) -> {
                        throw new ServiceException(failure.getStatusCode().value(), errorMessage(failure));
                    })
                    .body(CourseResponse.class);
            if (result == null) {
                throw new ServiceException(502, "provider вернул пустой ответ /internal/courses");
            }
            return result;
        } catch (ServiceException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ServiceException(502, "provider недоступен: " + e.getMessage());
        }
    }

    @Override
    public Topology.ProviderTopology info() {
        try {
            Topology.ProviderTopology info = client.get()
                    .uri("/internal/info")
                    .retrieve()
                    .onStatus(status -> status.isError(), (request, response) -> {
                        throw new ServiceException(response.getStatusCode().value(), errorMessage(response));
                    })
                    .body(Topology.ProviderTopology.class);
            if (info == null) {
                throw new ServiceException(502, "provider вернул пустой ответ /internal/info");
            }
            return info;
        } catch (ServiceException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ServiceException(502, "provider недоступен: " + e.getMessage());
        }
    }

    private String errorMessage(org.springframework.http.client.ClientHttpResponse response) {
        try {
            byte[] bytes = response.getBody().readAllBytes();
            String body = new String(bytes, StandardCharsets.UTF_8);
            ApiError error = objectMapper.readValue(body, ApiError.class);
            if (error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
            return "provider вернул HTTP " + response.getStatusCode().value();
        } catch (Exception e) {
            // если provider вернул не-JSON, отдаём короткий текст, а не HTML-страницу целиком
            return "provider вернул ошибку (" + e.getClass().getSimpleName() + ")";
        }
    }
}
