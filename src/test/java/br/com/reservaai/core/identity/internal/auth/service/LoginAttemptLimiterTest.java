package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.shared.exceptions.TooManyRequestsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptLimiterTest {

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private MutableClock clock;
    private LoginAttemptLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        limiter = new LoginAttemptLimiter(
                3, 5, Duration.ofMinutes(15), new InMemoryAttemptWindowStore(clock));
    }

    @Test
    void blocksAccountAfterMaxFailuresEvenFromAnotherIp() {
        for (int i = 0; i < 3; i++) limiter.recordFailure("1.1.1." + i, "ana@x.com");

        TooManyRequestsException ex = assertThrows(TooManyRequestsException.class,
                () -> limiter.checkAllowed("9.9.9.9", "ANA@x.com"));
        assertEquals(900, ex.getRetryAfterSeconds());
    }

    @Test
    void allowsBeforeLimit() {
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        assertDoesNotThrow(() -> limiter.checkAllowed("1.1.1.1", "ana@x.com"));
    }

    @Test
    void successClearsAccountCounter() {
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        limiter.recordSuccess("ana@x.com");
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        assertDoesNotThrow(() -> limiter.checkAllowed("2.2.2.2", "ana@x.com"));
    }

    @Test
    void unlocksAfterLockTime() {
        for (int i = 0; i < 3; i++) limiter.recordFailure("1.1.1.1", "ana@x.com");
        clock.now = clock.now.plus(Duration.ofMinutes(15));
        assertDoesNotThrow(() -> limiter.checkAllowed("2.2.2.2", "ana@x.com"));
    }

    @Test
    void blocksIpThatTriesManyAccounts() {
        for (int i = 0; i < 5; i++) limiter.recordFailure("7.7.7.7", "user" + i + "@x.com");

        assertThrows(TooManyRequestsException.class, () -> limiter.checkAllowed("7.7.7.7", "other@x.com"));
        assertDoesNotThrow(() -> limiter.checkAllowed("8.8.8.8", "other@x.com"));
    }

    @Test
    void failuresOutsideWindowDoNotAccumulate() {
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        clock.now = clock.now.plus(Duration.ofMinutes(16));
        limiter.recordFailure("1.1.1.1", "ana@x.com");
        assertDoesNotThrow(() -> limiter.checkAllowed("1.1.1.1", "ana@x.com"));
    }
}
