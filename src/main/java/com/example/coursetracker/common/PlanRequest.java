package com.example.coursetracker.common;

/** goal/courseCount приходят из UI; courseCount позволяет показать нереализуемый план. */
public record PlanRequest(
        String goal,
        int weeks,
        int hoursPerWeek,
        Double budget,
        String priority,
        Integer courseCount
) {
    public int effectiveCourseCount() {
        return courseCount == null ? 3 : courseCount;
    }
}
