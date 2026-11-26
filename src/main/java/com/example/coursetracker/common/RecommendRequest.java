package com.example.coursetracker.common;

public record RecommendRequest(
        String goal,
        String level,
        Double budget,
        String language,
        Boolean certificate,
        Integer hoursPerWeek
) {
}
