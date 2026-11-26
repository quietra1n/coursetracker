package com.example.coursetracker.common;

import java.util.List;
import java.util.Map;

public record CourseResponse(
        List<Course> courses,
        int total,
        int returned,
        boolean demoData,
        List<String> warnings,
        Map<String, String> sourceStatus
) {
}
