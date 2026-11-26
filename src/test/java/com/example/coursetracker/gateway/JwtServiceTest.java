package com.example.coursetracker.gateway;

import com.example.coursetracker.gateway.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void issuesAndVerifiesToken() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        JwtService jwt = new JwtService("test-secret-with-at-least-32-characters", 60, clock, new ObjectMapper());
        String token = jwt.generate("demo@example.com");
        assertEquals("demo@example.com", jwt.verify(token));
        assertEquals(3600, jwt.ttlSeconds());
    }

    @Test
    void rejectsExpiredAndMalformedTokens() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        JwtService jwt = new JwtService("test-secret-with-at-least-32-characters", 1, clock, new ObjectMapper());
        String token = jwt.generate("demo@example.com");
        clock.advance(Duration.ofMinutes(2));
        assertNull(jwt.verify(token));
        assertNull(jwt.verify("not-a-jwt"));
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
