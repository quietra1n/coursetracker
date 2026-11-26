package com.example.coursetracker.catalog.cache;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** LRU-кэш ответов: TTL 12 минут, не более 200 записей. Метрики pt.cache.*. */
@Component
public class ResponseCache {
    private final Map<String, Entry> entries = new LinkedHashMap<>(256, 0.75f, true);
    private final Duration ttl;
    private final int maxEntries;
    private final Clock clock;
    private final Counter access;
    private final Counter hit;
    private final Counter miss;
    private final Counter eviction;

    public ResponseCache(@Value("${app.cache.ttl-minutes:12}") long ttlMinutes,
                         @Value("${app.cache.max-entries:200}") int maxEntries,
                         Clock clock,
                         MeterRegistry registry) {
        this.ttl = Duration.ofMinutes(ttlMinutes);
        this.maxEntries = maxEntries;
        this.clock = clock;
        this.access = Counter.builder("pt.cache.access").description("Обращения к кэшу catalog").register(registry);
        this.hit = Counter.builder("pt.cache.hit").register(registry);
        this.miss = Counter.builder("pt.cache.miss").register(registry);
        this.eviction = Counter.builder("pt.cache.eviction").register(registry);
        Gauge.builder("pt.cache.size", this, ResponseCache::size).register(registry);
    }

    public synchronized <T> Optional<T> get(String key, Class<T> type) {
        access.increment();
        Entry entry = entries.get(key);
        if (entry == null) {
            miss.increment();
            return Optional.empty();
        }
        if (!clock.instant().isBefore(entry.expiresAt)) {
            entries.remove(key);
            miss.increment();
            return Optional.empty();
        }
        hit.increment();
        return Optional.of(type.cast(entry.value));
    }

    public synchronized void put(String key, Object value) {
        entries.put(key, new Entry(value, clock.instant().plus(ttl)));
        while (entries.size() > maxEntries) {
            Iterator<String> iterator = entries.keySet().iterator();
            iterator.next();
            iterator.remove();
            eviction.increment();
        }
    }

    public synchronized void clear() {
        entries.clear();
    }

    public synchronized int size() {
        return entries.size();
    }

    private record Entry(Object value, Instant expiresAt) {
    }
}
