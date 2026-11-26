package com.example.coursetracker.catalog;

import com.example.coursetracker.catalog.cache.ResponseCache;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class ResponseCacheTest {

    @Test
    void expiresEntryAfterTtl() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        ResponseCache cache = new ResponseCache(12, 200, clock, new SimpleMeterRegistry());
        cache.put("key", "value");
        assertEquals("value", cache.get("key", String.class).orElseThrow());
        clock.advance(Duration.ofMinutes(13));
        assertTrue(cache.get("key", String.class).isEmpty());
    }

    @Test
    void evictsLeastRecentlyUsedEntry() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        ResponseCache cache = new ResponseCache(12, 2, clock, new SimpleMeterRegistry());
        cache.put("a", "1");
        cache.put("b", "2");
        cache.get("a", String.class); // a стал недавно использованным
        cache.put("c", "3");
        assertEquals(2, cache.size());
        assertTrue(cache.get("b", String.class).isEmpty());
        assertEquals("1", cache.get("a", String.class).orElseThrow());
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        private MutableClock(Instant now) {
            this.now = now;
        }

        private void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
