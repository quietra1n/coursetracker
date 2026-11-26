package com.example.coursetracker.catalog;

import com.example.coursetracker.catalog.cache.CacheKeyNormalizer;
import com.example.coursetracker.common.CourseQuery;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CacheKeyNormalizerTest {

    @Test
    void normalizesCaseAndWhitespace() {
        CourseQuery first = new CourseQuery(" Java ", "middle", null, null, "RU", true, false, 10);
        CourseQuery second = new CourseQuery("java", "MIDDLE", null, null, "ru", true, false, 10);
        assertEquals(CacheKeyNormalizer.normalize(first), CacheKeyNormalizer.normalize(second));
    }

    @Test
    void distinguishesRealOnlyAndLimit() {
        CourseQuery demo = new CourseQuery("java", null, null, null, null, null, false, 10);
        CourseQuery real = new CourseQuery("java", null, null, null, null, null, true, 10);
        assertNotEquals(CacheKeyNormalizer.normalize(demo), CacheKeyNormalizer.normalize(real));

        CourseQuery limited = new CourseQuery("java", null, null, null, null, null, false, 3);
        assertNotEquals(CacheKeyNormalizer.normalize(demo), CacheKeyNormalizer.normalize(limited));
    }
}
