package com.example.coursetracker.provider.source;

import com.example.coursetracker.common.Course;
import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.common.Topology;
import com.example.coursetracker.common.source.CourseSource;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @Primary-источник catalog'а: обращения к платформам идут по сети, а не локальным методом.
 * При блокировке/ошибке возвращаются только явно помеченные демо-записи + предупреждение.
 */
@Component
@Primary
public class RemoteCourseSource implements CourseSource {
    private final PlatformClient client;
    private final SourceBreaker breaker;
    private final DemoCourseSource demo;
    private final Map<String, String> lastStatus = new ConcurrentHashMap<>();

    public RemoteCourseSource(PlatformClient client, SourceBreaker breaker, DemoCourseSource demo) {
        this.client = client;
        this.breaker = breaker;
        this.demo = demo;
        SourceBreaker.PLATFORMS.forEach(p -> lastStatus.put(p, "not requested"));
    }

    @Override
    public CourseResponse getCourses(CourseQuery query) {
        List<Course> all = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<String, String> statuses = new LinkedHashMap<>();

        for (String platform : SourceBreaker.PLATFORMS) {
            if (!breaker.allowsRequest(platform)) {
                String status = "цепь открыта (60 с)";
                statuses.put(platform, status);
                lastStatus.put(platform, status);
                warnings.add("Данные демонстрационные: " + platform + " недоступна, цепь открыта на 60 с.");
                all.addAll(demo.demoFor(platform));
                continue;
            }
            try {
                List<Course> real = client.fetch(platform);
                breaker.recordSuccess(platform);
                if (real.isEmpty()) {
                    String status = "HTTP 200 (пустой ответ)";
                    statuses.put(platform, status);
                    lastStatus.put(platform, status);
                    warnings.add("Данные демонстрационные: " + platform + " вернула пустой список.");
                    all.addAll(demo.demoFor(platform));
                } else {
                    statuses.put(platform, "HTTP 200 (реальные данные)");
                    lastStatus.put(platform, "HTTP 200 (реальные данные)");
                    all.addAll(real);
                }
            } catch (PlatformClient.PlatformHttpException e) {
                breaker.recordFailure(platform);
                String status = "HTTP " + e.status();
                statuses.put(platform, status);
                lastStatus.put(platform, status);
                warnings.add("Данные демонстрационные, платформа " + platform + " вернула HTTP " + e.status() + ".");
                all.addAll(demo.demoFor(platform));
            } catch (Exception e) {
                breaker.recordFailure(platform);
                String status = "сетевая ошибка (" + e.getClass().getSimpleName() + ")";
                statuses.put(platform, status);
                lastStatus.put(platform, status);
                warnings.add("Данные демонстрационные: платформа " + platform + " недоступна (" + status + ").");
                all.addAll(demo.demoFor(platform));
            }
        }

        List<Course> filtered = all.stream()
                .filter(c -> matches(c, query))
                .sorted(Comparator.comparing(Course::title))
                .limit(query.limit())
                .toList();
        boolean demoData = filtered.stream().anyMatch(Course::demo);
        if (query.realOnly() && filtered.stream().noneMatch(c -> !c.demo())) {
            warnings.add("Реальных курсов нет: все доступные записи демонстрационные.");
        }
        return new CourseResponse(filtered, filtered.size(), filtered.size(), demoData, warnings, statuses);
    }

    private boolean matches(Course course, CourseQuery q) {
        if (q.topic() != null && !q.topic().isBlank()) {
            String needle = q.topic().toLowerCase(Locale.ROOT);
            String topic = course.topic() == null ? "" : course.topic().toLowerCase(Locale.ROOT);
            String title = course.title() == null ? "" : course.title().toLowerCase(Locale.ROOT);
            // Тема ищется и в теме, и в названии: "Docker" находил курс с темой DevOps.
            if (!topic.contains(needle) && !title.contains(needle)) return false;
        }
        if (q.level() != null && !course.level().equalsIgnoreCase(q.level())) return false;
        if (q.platform() != null && !course.platform().equalsIgnoreCase(q.platform())) return false;
        if (q.language() != null && !q.language().equalsIgnoreCase(course.language())) return false;
        if (Boolean.TRUE.equals(q.certificate()) && !course.certificate()) return false;
        if (q.maxPrice() != null && course.price() != null && course.price() > q.maxPrice()) return false;
        if (q.realOnly() && course.demo()) return false;
        return true;
    }

    @Override
    public Topology.ProviderTopology info() {
        return new Topology.ProviderTopology(
                "provider", "UP", List.copyOf(lastStatus.keySet()), breaker.openBreakers()
        );
    }
}
