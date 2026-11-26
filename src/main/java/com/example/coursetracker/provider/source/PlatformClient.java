package com.example.coursetracker.provider.source;

import com.example.coursetracker.common.Course;
import com.fasterxml.jackson.databind.JsonNode;
import io.micrometer.core.instrument.Counter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Реальные HTTP-запросы к внешним платформам. Никаких выдуманных данных:
 * если запрос не удался, поднимается PlatformHttpException с настоящим кодом ответа.
 */
@Component
public class PlatformClient {
    private final RestClient restClient;
    private final Counter requests;
    private final String stepikUrl;
    private final String courseraUrl;
    private final String udemyUrl;

    public PlatformClient(RestClient externalRestClient,
                          Counter sourceRequests,
                          @Value("${app.external.stepik-url}") String stepikUrl,
                          @Value("${app.external.coursera-url}") String courseraUrl,
                          @Value("${app.external.udemy-url}") String udemyUrl) {
        this.restClient = externalRestClient;
        this.requests = sourceRequests;
        this.stepikUrl = stepikUrl;
        this.courseraUrl = courseraUrl;
        this.udemyUrl = udemyUrl;
    }

    public List<Course> fetch(String platform) {
        String url = switch (platform) {
            case "Stepik" -> stepikUrl;
            case "Coursera" -> courseraUrl;
            case "Udemy" -> udemyUrl;
            default -> throw new IllegalArgumentException("Неизвестная платформа: " + platform);
        };
        JsonNode body = restClient.get()
                .uri(url)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw new PlatformHttpException(platform, response.getStatusCode().value());
                })
                .body(JsonNode.class);
        requests.increment();
        if (body == null) {
            return List.of();
        }
        return parse(platform, body);
    }

    private List<Course> parse(String platform, JsonNode body) {
        JsonNode items = switch (platform) {
            case "Stepik" -> body.path("courses");
            case "Coursera" -> body.path("elements");
            case "Udemy" -> body.path("results");
            default -> body;
        };
        List<Course> courses = new ArrayList<>();
        if (!items.isArray()) {
            return courses;
        }
        for (JsonNode item : items) {
            if (courses.size() >= 10) {
                break;
            }
            String id = switch (platform) {
                case "Stepik" -> text(item, "id");
                case "Coursera" -> firstNonBlank(text(item, "id"), text(item, "courseId"));
                case "Udemy" -> text(item, "id");
                default -> null;
            };
            String title = firstNonBlank(text(item, "title"), text(item, "name"));
            if (id == null || title == null || title.isBlank()) {
                continue;
            }
            String language = "coursera".equalsIgnoreCase(platform)
                    ? (item.path("primaryLanguages").isArray() && item.path("primaryLanguages").size() > 0
                        ? item.path("primaryLanguages").get(0).asText() : null)
                    : text(item, "language");
            Double price = "Udemy".equals(platform) ? parsePrice(text(item, "price")) : null;
            String courseId = platform.toLowerCase(Locale.ROOT) + "-" + id;
            courses.add(new Course(
                    courseId,
                    title,
                    platform,
                    text(item, "authorName"),
                    inferTopic(title),
                    "не указан",
                    0,
                    0,
                    language,
                    price,
                    Boolean.FALSE,
                    null,
                    null,
                    Boolean.FALSE,
                    switch (platform) {
                        case "Stepik" -> "https://stepik.org/course/" + id;
                        case "Coursera" -> "https://www.coursera.org/learn/" + id;
                        default -> firstNonBlank(text(item, "url"), "https://www.udemy.com/course/" + id);
                    },
                    text(item, "description"),
                    false,
                    "HTTP 200 (реальные данные)"
            ));
        }
        return courses;
    }

    private static String inferTopic(String title) {
        String t = title.toLowerCase(Locale.ROOT);
        if (t.contains("java") || t.contains("spring")) return "Java";
        if (t.contains("devops") || t.contains("docker") || t.contains("kubernetes") || t.contains("cloud")) return "DevOps";
        if (t.contains("sql") || t.contains("database")) return "SQL";
        return "Общий";
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static String firstNonBlank(String a, String b) {
        return a != null && !a.isBlank() ? a : (b != null && !b.isBlank() ? b : null);
    }

    private static Double parsePrice(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(raw.replaceAll("[^0-9.,]", "").replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static final class PlatformHttpException extends RuntimeException {
        private final String platform;
        private final int status;

        public PlatformHttpException(String platform, int status) {
            super(platform + " вернул HTTP " + status);
            this.platform = platform;
            this.status = status;
        }

        public String platform() {
            return platform;
        }

        public int status() {
            return status;
        }
    }
}
