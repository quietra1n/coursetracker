package com.example.coursetracker.common;

public record ProgressCalcResponse(
        String courseId,
        int percent,
        String status,
        String warning,
        long daysLeft
) {
}
