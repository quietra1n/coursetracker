package com.example.coursetracker.common;

/** Фильтры каталога; используются и в gateway, и в catalog, и в provider. */
public record CourseQuery(
        String topic,
        String level,
        String platform,
        Double maxPrice,
        String language,
        Boolean certificate,
        Boolean realOnly,
        Integer limit
) {
    public CourseQuery {
        realOnly = Boolean.TRUE.equals(realOnly); // отсутствующий параметр = false
        if (limit == null || limit <= 0 || limit > 10) {
            limit = 10; // каталог никогда не возвращает больше 10 результатов
        }
    }

    public static CourseQuery all() {
        return new CourseQuery(null, null, null, null, null, null, false, 10);
    }
}
