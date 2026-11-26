package com.example.coursetracker.common;

import java.time.LocalDate;

public record ProgressCalcRequest(
        String courseId,
        int doneModules,
        int totalModules,
        LocalDate deadline,
        LocalDate today
) {
    public LocalDate effectiveToday() {
        return today == null ? LocalDate.now() : today;
    }
}
