package com.example.coursetracker.provider;

import com.example.coursetracker.provider.source.SourceBreaker;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class SourceBreakerTest {

    @Test
    void opensAfterThreeFailuresAndBlocksRequests() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SourceBreaker breaker = new SourceBreaker(3, 60, clock, new SimpleMeterRegistry());
        assertTrue(breaker.allowsRequest("Stepik"));
        breaker.recordFailure("Stepik");
        breaker.recordFailure("Stepik");
        assertFalse(breaker.isOpen("Stepik"));
        breaker.recordFailure("Stepik");
        assertTrue(breaker.isOpen("Stepik"));
        assertFalse(breaker.allowsRequest("Stepik"));
    }

    @Test
    void allowsOneProbeAfterOpenWindowAndResetsOnSuccess() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SourceBreaker breaker = new SourceBreaker(3, 60, clock, new SimpleMeterRegistry());
        for (int i = 0; i < 3; i++) {
            breaker.recordFailure("Coursera");
        }
        clock.advance(Duration.ofSeconds(61));
        assertTrue(breaker.allowsRequest("Coursera"), "после 60 с разрешён пробный запрос");
        assertFalse(breaker.allowsRequest("Coursera"), "второй запрос не разрешён во время пробы");
        breaker.recordSuccess("Coursera");
        assertFalse(breaker.isOpen("Coursera"));
        assertEquals(0, breaker.openFailures("Coursera"));
        assertTrue(breaker.allowsRequest("Coursera"));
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
