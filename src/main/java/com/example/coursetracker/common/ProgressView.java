package com.example.coursetracker.common;

import java.time.LocalDate;

public record ProgressView(
        Long id,
        String courseId,
        String title,
        int doneModules,
        int totalModules,
        int percent,
        String status,
        LocalDate deadline,
        String notes,
        String warning
) {
}
