package com.example.coursetracker.provider.source;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Простой circuit breaker: 3 ошибки -> цепь открыта 60 с -> один пробный запрос.
 * Метрика pt.source.breaker.open{platform} = 1, когда цепь открыта.
 */
@Component
public class SourceBreaker {
    public static final List<String> PLATFORMS = List.of("Stepik", "Coursera", "Udemy");

    private final int failuresToOpen;
    private final Duration openDuration;
    private final Clock clock;
    private final Map<String, State> states = new ConcurrentHashMap<>();

    public SourceBreaker(@Value("${app.external.breaker.failures-to-open:3}") int failuresToOpen,
                         @Value("${app.external.breaker.open-seconds:60}") long openSeconds,
                         Clock clock,
                         MeterRegistry registry) {
        this.failuresToOpen = failuresToOpen;
        this.openDuration = Duration.ofSeconds(openSeconds);
        this.clock = clock;
        PLATFORMS.forEach(platform -> states.put(platform, new State(platform, registry)));
    }

    public boolean allowsRequest(String platform) {
        State state = states.computeIfAbsent(platform, p -> new State(p, null));
        if (state.openedAt == null) {
            return true;
        }
        Instant now = clock.instant();
        if (!now.isBefore(state.openedAt.plus(openDuration))) {
            return state.probeInProgress.compareAndSet(false, true); // один пробный запрос
        }
        return false;
    }

    public void recordSuccess(String platform) {
        State state = states.computeIfAbsent(platform, p -> new State(p, null));
        state.failures.set(0);
        state.openedAt = null;
        state.probeInProgress.set(false);
        state.openGauge.set(0);
    }

    public void recordFailure(String platform) {
        State state = states.computeIfAbsent(platform, p -> new State(p, null));
        boolean wasProbe = state.probeInProgress.getAndSet(false);
        int failures = state.failures.incrementAndGet();
        if (failures >= failuresToOpen || wasProbe) {
            state.openedAt = clock.instant();
            state.openGauge.set(1);
        }
    }

    public int openFailures(String platform) {
        return states.getOrDefault(platform, new State(platform, null)).failures.get();
    }

    public boolean isOpen(String platform) {
        State state = states.getOrDefault(platform, new State(platform, null));
        return state.openedAt != null && clock.instant().isBefore(state.openedAt.plus(openDuration));
    }

    public Map<String, Integer> openBreakers() {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String platform : PLATFORMS) {
            result.put(platform, isOpen(platform) ? 1 : 0);
        }
        return result;
    }

    private static final class State {
        private final AtomicInteger failures = new AtomicInteger();
        private final AtomicBoolean probeInProgress = new AtomicBoolean();
        private final AtomicInteger openGauge = new AtomicInteger();
        private volatile Instant openedAt;

        private State(String platform, MeterRegistry registry) {
            if (registry != null) {
                Gauge.builder("pt.source.breaker.open", openGauge, AtomicInteger::get)
                        .description("Цепь к источнику открыта (1) или закрыта (0)")
                        .tag("platform", platform)
                        .register(registry);
            }
        }
    }
}
