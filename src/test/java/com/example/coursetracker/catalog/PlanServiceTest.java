package com.example.coursetracker.catalog;

import com.example.coursetracker.catalog.service.PlanService;
import com.example.coursetracker.catalog.service.ScoringService;
import com.example.coursetracker.common.Course;
import com.example.coursetracker.common.PlanRequest;
import com.example.coursetracker.common.PlanResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlanServiceTest {
    private final PlanService planService = new PlanService(new ScoringService());
    private final List<Course> courses = List.of(
            Course.demo("j1", "Java", "Stepik", "Java", "middle", 5, 10, 0.0, 4.8, "ru", true, "HTTP 401"),
            Course.demo("d1", "DevOps", "Coursera", "DevOps", "beginner", 6, 8, 40.0, 4.5, "en", true, "HTTP 403")
    );

    @Test
    void buildsWeeklyPlanWithExplanationAndForecast() {
        PlanResponse response = planService.build(
                new PlanRequest("Java", 12, 6, 100.0, "глубина", 2), courses);
        assertEquals(12, response.weeks().size());
        assertEquals(2, response.selectedCourses());
        assertEquals(72, response.availableHours());
        assertTrue(response.explanation().contains("весам"));
        assertFalse(response.forecast6m().isBlank());
        assertTrue(response.demoData());
    }

    @Test
    void rejectsOneHourPerWeekForTwentyCourses() {
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> planService.build(new PlanRequest("Java", 12, 1, 100.0, "скорость", 20), courses));
        assertTrue(exception.getMessage().contains("Невозможно построить план"));
        assertTrue(exception.getMessage().contains("20 курсов"));
    }

    @Test
    void rejectsZeroWeeks() {
        assertThrows(IllegalStateException.class,
                () -> planService.build(new PlanRequest("Java", 0, 6, null, "скорость", 2), courses));
    }
}
