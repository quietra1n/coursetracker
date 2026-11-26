package com.example.coursetracker.provider;

import com.example.coursetracker.common.Course;
import com.example.coursetracker.common.CourseQuery;
import com.example.coursetracker.common.CourseResponse;
import com.example.coursetracker.provider.source.DemoCourseSource;
import com.example.coursetracker.provider.source.PlatformClient;
import com.example.coursetracker.provider.source.RemoteCourseSource;
import com.example.coursetracker.provider.source.SourceBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Фэйк на месте сетевого клиента: ни одного выхода в интернет в юнит-тестах. */
class RemoteCourseSourceTest {

    @Test
    void returnsClearlyMarkedDemoDataWhenPlatformResponds401() {
        RemoteCourseSource source = sourceWith(platform -> {
            if ("Stepik".equals(platform)) {
                throw new PlatformClient.PlatformHttpException("Stepik", 401);
            }
            return List.<Course>of();
        });

        CourseResponse response = source.getCourses(CourseQuery.all());
        assertTrue(response.demoData());
        assertTrue(response.warnings().stream().anyMatch(w -> w.contains("HTTP 401")));
        assertTrue(response.courses().stream().allMatch(Course::demo));
        assertTrue(response.courses().stream().allMatch(c -> c.title().startsWith("[ДЕМО]")));
    }

    @Test
    void realOnlyReportsThatThereAreNoRealCourses() {
        RemoteCourseSource source = sourceWith(platform -> {
            throw new PlatformClient.PlatformHttpException(platform, 403);
        });

        CourseResponse response = source.getCourses(new CourseQuery(null, null, null, null, null, null, true, 10));
        assertTrue(response.courses().isEmpty());
        assertTrue(response.warnings().stream().anyMatch(w -> w.contains("Реальных курсов нет")));
    }

    @Test
    void topicFilterAlsoMatchesCourseTitle() {
        RemoteCourseSource source = sourceWith(platform -> {
            throw new PlatformClient.PlatformHttpException(platform, 401);
        });

        CourseResponse response = source.getCourses(new CourseQuery("Docker", null, null, null, null, null, false, 10));
        assertEquals(1, response.returned());
        assertTrue(response.courses().get(0).title().contains("Docker"));
    }

    private RemoteCourseSource sourceWith(PlatformFetcher fetcher) {
        PlatformClient client = new PlatformClient(null, null, "", "", "") {
            @Override
            public List<Course> fetch(String platform) {
                return fetcher.fetch(platform);
            }
        };
        return new RemoteCourseSource(client,
                new SourceBreaker(3, 60, Clock.systemUTC(), new SimpleMeterRegistry()), new DemoCourseSource());
    }

    @FunctionalInterface
    private interface PlatformFetcher {
        List<Course> fetch(String platform);
    }
}
