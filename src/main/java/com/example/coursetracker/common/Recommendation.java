package com.example.coursetracker.common;

public record Recommendation(
        Course course,
        double score,
        String scoreExplanation
) {
}
