package com.example.coursetracker.common;

import java.util.Objects;

/**
 * Нормализованная модель курса. Одна и та же форма данных используется всеми тремя сервисами.
 * Поля demo/sourceStatus делают происхождение данных явным: вымышленные курсы никогда
 * не выдаются за реальные.
 */
public record Course(
        String id,
        String title,
        String platform,
        String author,
        String topic,
        String level,
        int hoursPerWeek,
        int weeks,
        String language,
        Double price,
        boolean free,
        Double rating,
        String startDate,
        boolean certificate,
        String url,
        String description,
        boolean demo,
        String sourceStatus
) {
    public Course {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
    }

    /** Демо-запись: префикс в названии и статус источника видны в UI и API. */
    public static Course demo(String id, String title, String platform, String topic, String level,
                              int hoursPerWeek, int weeks, Double price, Double rating,
                              String language, boolean certificate, String sourceStatus) {
        return new Course(
                id, "[ДЕМО] " + title, platform, "Демонстрационный автор", topic, level,
                hoursPerWeek, weeks, language, price, price == null || price == 0.0,
                rating, null, certificate, "https://example.org/demo/" + id,
                "Демонстрационные данные: платформа не предоставила информацию.", true, sourceStatus
        );
    }
}
