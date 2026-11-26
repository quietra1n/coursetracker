package com.example.coursetracker.gateway.client;

import com.example.coursetracker.common.ApiError;
import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import com.example.coursetracker.common.ProgressCalcRequest;
import com.example.coursetracker.common.ProgressCalcResponse;
import com.example.coursetracker.common.RecommendRequest;
import com.example.coursetracker.common.Recommendation;
import com.example.coursetracker.common.ServiceException;
import com.example.coursetracker.common.Topology;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Реальный HTTP-вызов gateway -> catalog.Ошибки пробрасываются как JSON-сообщения. */
@Component
public class CatalogClient {
    private final RestClient client;
    private final ObjectMapper objectMapper;

    public CatalogClient(RestClient catalogRestClient, ObjectMapper objectMapper) {
        this.client = catalogRestClient;
        this.objectMapper = objectMapper;
    }

    public CourseResponse getCourses(CourseQuery q) {
        return client.get()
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
                .onStatus(status -> status.isError(), (request, response) -> {
                    throw upstream(response);
                })
                .body(CourseResponse.class);
    }

    public PlanResponse plan(PlanRequest request) {
        return post("/internal/plan", request, PlanResponse.class);
    }

    public Recommendation recommend(RecommendRequest request) {
        return post("/internal/recommend", request, Recommendation.class);
    }

    public ProgressCalcResponse progress(ProgressCalcRequest request) {
        return post("/internal/progress", request, ProgressCalcResponse.class);
    }

    public Topology.CatalogTopology info() {
        return client.get()
                .uri("/internal/info")
                .retrieve()
                .onStatus(status -> status.isError(), (request, response) -> {
                    throw upstream(response);
                })
                .body(Topology.CatalogTopology.class);
    }

    private <T> T post(String path, Object body, Class<T> type) {
        try {
            T result = client.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(status -> status.isError(), (request, response) -> {
                        throw upstream(response);
                    })
                    .body(type);
            if (result == null) {
                throw new ServiceException(502, "upstream_error", "catalog вернул пустой ответ " + path);
            }
            return result;
        } catch (ServiceException e) {
            throw e;
        } catch (RestClientException e) {
            throw new ServiceException(502, "catalog недоступен: " + e.getMessage());
        }
    }

    /** Переносим и текст, и код ошибки catalog: invalid_request должен дойти до /api/**. */
    private ServiceException upstream(org.springframework.http.client.ClientHttpResponse response) {
        int status = 502;
        try {
            status = response.getStatusCode().value();
            String body = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
            ApiError error = objectMapper.readValue(body, ApiError.class);
            if (error.message() != null && !error.message().isBlank()) {
                return new ServiceException(status, error.error(), error.message());
            }
        } catch (Exception ignored) {
            // не-JSON от внутреннего сервиса: отдаём короткий текст статуса
        }
        return new ServiceException(status, "upstream_error", "catalog вернул HTTP " + status);
    }
}
