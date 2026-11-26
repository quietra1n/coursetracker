package com.example.coursetracker.catalog.cache;

import com.example.coursetracker.common.CourseQuery;

import java.util.Locale;

/** Нормализация ключа: регистр/пробелы не создают разные записи кэша. */
public final class CacheKeyNormalizer {
    private CacheKeyNormalizer() {
    }

    public static String normalize(CourseQuery q) {
        return String.join("|",
                part("topic", q.topic()),
                part("level", q.level()),
                part("platform", q.platform()),
                part("maxPrice", q.maxPrice()),
                part("language", q.language()),
                part("certificate", q.certificate()),
                part("realOnly", q.realOnly()),
                part("limit", q.limit())
        );
    }

    private static String part(String name, Object value) {
        if (value == null) {
            return name + "=-";
        }
        String normalized = value.toString().trim().toLowerCase(Locale.ROOT);
        return name + "=" + normalized;
    }
}
