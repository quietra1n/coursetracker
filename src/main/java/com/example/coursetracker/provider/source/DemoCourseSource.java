package com.example.coursetracker.provider.source;

import com.example.coursetracker.common.Course;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Явно помеченные демонстрационные данные. Используются только при недоступности источника. */
@Component
public class DemoCourseSource {
    private final Map<String, List<Course>> byPlatform = Map.of(
            "Stepik", List.of(
                    Course.demo("demo-stepik-java", "Java: основы и практика", "Stepik", "Java", "beginner",
                            4, 12, 0.0, 4.7, "ru", true, "HTTP 401"),
                    Course.demo("demo-stepik-sql", "SQL для анализа данных", "Stepik", "SQL", "beginner",
                            3, 8, 0.0, 4.6, "ru", false, "HTTP 401"),
                    Course.demo("demo-stepik-spring", "Spring Boot на практике", "Stepik", "Spring", "middle",
                            5, 10, 0.0, 4.8, "ru", true, "HTTP 401")
            ),
            "Coursera", List.of(
                    Course.demo("demo-coursera-devops", "DevOps Foundations", "Coursera", "DevOps", "beginner",
                            6, 8, 49.0, 4.5, "en", true, "HTTP 403"),
                    Course.demo("demo-coursera-java", "Java Programming and Software Engineering", "Coursera", "Java", "middle",
                            7, 12, 59.0, 4.6, "en", true, "HTTP 403"),
                    Course.demo("demo-coursera-cloud", "Cloud Computing Basics", "Coursera", "DevOps", "beginner",
                            4, 6, 39.0, 4.4, "en", false, "HTTP 403")
            ),
            "Udemy", List.of(
                    Course.demo("demo-udemy-docker", "Docker и Kubernetes с нуля", "Udemy", "DevOps", "middle",
                            6, 9, 29.0, 4.7, "ru", true, "HTTP 429"),
                    Course.demo("demo-udemy-spring", "Spring Boot 3: полный курс", "Udemy", "Spring", "advanced",
                            8, 14, 34.0, 4.8, "ru", true, "HTTP 429"),
                    Course.demo("demo-udemy-sql", "SQL: продвинутый уровень", "Udemy", "SQL", "advanced",
                            5, 10, 24.0, 4.5, "en", false, "HTTP 429")
            )
    );

    public List<Course> demoFor(String platform) {
        return byPlatform.getOrDefault(platform, List.of());
    }

    public List<Course> all() {
        return byPlatform.values().stream().flatMap(List::stream).toList();
    }
}
