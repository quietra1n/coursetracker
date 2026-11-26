package com.example.coursetracker.common;

import java.time.LocalDate;

public record ProgressUpdateRequest(
        String courseId,
        String title,
        int doneModules,
        int totalModules,
        LocalDate deadline,
        String notes
) {
}
