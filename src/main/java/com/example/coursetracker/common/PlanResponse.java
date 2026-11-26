package com.example.coursetracker.common;

import java.util.List;

public record PlanResponse(
        List<PlanWeek> weeks,
        int selectedCourses,
        int availableHours,
        int plannedHours,
        String explanation,
        List<String> bottlenecks,
        List<String> alternatives,
        String forecast3m,
        String forecast6m,
        boolean demoData
) {
}
