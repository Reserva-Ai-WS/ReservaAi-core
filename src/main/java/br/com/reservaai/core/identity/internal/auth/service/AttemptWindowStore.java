package br.com.reservaai.core.identity.internal.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory fixed-window counter store shared by authentication rate limiters.
 */
final class AttemptWindowStore {

    private static final int MAX_KEYS = 50_000;

    private static final class Counter {
        int count;
        Instant windowEnd;
        Instant blockedUntil;
    }

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final Duration lockTime;
    private final Clock clock;

    AttemptWindowStore(Duration lockTime, Clock clock) {
        this.lockTime = lockTime;
        this.clock = clock;
    }

    Instant now() {
        return clock.instant();
    }

    long remainingSeconds(String key, Instant now) {
        Counter c = counters.get(key);
        if (c == null || c.blockedUntil == null || !c.blockedUntil.isAfter(now)) {
            return 0;
        }
        return Math.max(1, Duration.between(now, c.blockedUntil).toSeconds());
    }

    void record(String key, int max, Instant now) {
        evictIfNeeded(now);
        counters.compute(key, (k, c) -> {
            if (c == null || expired(c, now)) {
                c = new Counter();
                c.windowEnd = now.plus(lockTime);
            }
            if (c.blockedUntil == null && ++c.count >= max) {
                c.blockedUntil = now.plus(lockTime);
            }
            return c;
        });
    }

    boolean tryConsume(String key, int max, Instant now) {
        evictIfNeeded(now);
        AtomicBoolean allowed = new AtomicBoolean(false);
        counters.compute(key, (k, c) -> {
            if (c != null && c.blockedUntil != null && c.blockedUntil.isAfter(now)) {
                return c;
            }
            if (c == null || expired(c, now)) {
                c = new Counter();
                c.windowEnd = now.plus(lockTime);
            }
            if (++c.count >= max) {
                c.blockedUntil = now.plus(lockTime);
            }
            allowed.set(true);
            return c;
        });
        return allowed.get();
    }

    void remove(String key) {
        counters.remove(key);
    }

    void clear() {
        counters.clear();
    }

    private void evictIfNeeded(Instant now) {
        if (counters.size() > MAX_KEYS) {
            counters.entrySet().removeIf(e -> expired(e.getValue(), now));
        }
    }

    private boolean expired(Counter c, Instant now) {
        Instant end = c.blockedUntil != null ? c.blockedUntil : c.windowEnd;
        return end != null && !end.isAfter(now);
    }

    static long minutes(long seconds) {
        return Math.max(1, (seconds + 59) / 60);
    }

    static String accountKey(String username) {
        return "u:" + normalize(username);
    }

    static String ipKey(String ip) {
        return "ip:" + (ip == null ? "" : ip.trim());
    }

    static String emailKey(String email) {
        return "email:" + normalize(email);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
