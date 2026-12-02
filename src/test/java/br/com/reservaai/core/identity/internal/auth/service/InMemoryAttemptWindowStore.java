package br.com.reservaai.core.identity.internal.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory {@link AttemptWindowStore} used by the unit tests so they can control the clock.
 */
class InMemoryAttemptWindowStore implements AttemptWindowStore {

    private static final int MAX_KEYS = 50_000;

    private static final class Counter {
        int count;
        Instant windowEnd;
        Instant blockedUntil;
    }

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final Clock clock;

    InMemoryAttemptWindowStore(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Instant now() {
        return clock.instant();
    }

    @Override
    public long remainingSeconds(String key, Instant now) {
        Counter counter = counters.get(key);
        if (counter == null || counter.blockedUntil == null || !counter.blockedUntil.isAfter(now)) {
            return 0;
        }
        return Math.max(1, Duration.between(now, counter.blockedUntil).toSeconds());
    }

    @Override
    public void record(String key, int max, Instant now, Duration window) {
        evictIfNeeded(now);
        counters.compute(key, (k, counter) -> {
            if (counter == null || expired(counter, now)) {
                counter = new Counter();
                counter.windowEnd = now.plus(window);
            }
            if (counter.blockedUntil == null && ++counter.count >= max) {
                counter.blockedUntil = now.plus(window);
            }
            return counter;
        });
    }

    @Override
    public boolean tryConsume(String key, int max, Instant now, Duration window) {
        evictIfNeeded(now);
        AtomicBoolean allowed = new AtomicBoolean(false);
        counters.compute(key, (k, counter) -> {
            if (counter != null && counter.blockedUntil != null && counter.blockedUntil.isAfter(now)) {
                return counter;
            }
            if (counter == null || expired(counter, now)) {
                counter = new Counter();
                counter.windowEnd = now.plus(window);
            }
            if (++counter.count >= max) {
                counter.blockedUntil = now.plus(window);
            }
            allowed.set(true);
            return counter;
        });
        return allowed.get();
    }

    @Override
    public void remove(String key) {
        counters.remove(key);
    }

    @Override
    public void clear() {
        counters.clear();
    }

    private void evictIfNeeded(Instant now) {
        if (counters.size() > MAX_KEYS) {
            counters.entrySet().removeIf(entry -> expired(entry.getValue(), now));
        }
    }

    private boolean expired(Counter counter, Instant now) {
        Instant end = counter.blockedUntil != null ? counter.blockedUntil : counter.windowEnd;
        return end != null && !end.isAfter(now);
    }
}
