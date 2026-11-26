package com.example.coursetracker.common;

public record PlanWeek(
        int week,
        String courseId,
        String courseTitle,
        double hoursPerWeek,
        String focus
) {
}
