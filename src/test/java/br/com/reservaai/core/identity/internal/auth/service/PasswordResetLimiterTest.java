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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordResetLimiterTest {

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private MutableClock clock;
    private PasswordResetLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        limiter = new PasswordResetLimiter(
                3, 5, Duration.ofMinutes(15), new InMemoryAttemptWindowStore(clock));
    }

    @Test
    void blocksAccountAfterMaxRequests() {
        for (int i = 0; i < 3; i++) limiter.acquire("1.1.1." + i, "ana@x.com");

        TooManyRequestsException ex = assertThrows(TooManyRequestsException.class,
                () -> limiter.acquire("9.9.9.9", "ANA@x.com"));
        assertEquals(900, ex.getRetryAfterSeconds());
    }

    @Test
    void allowsBeforeLimit() {
        limiter.acquire("1.1.1.1", "ana@x.com");
        limiter.acquire("1.1.1.1", "ana@x.com");
        assertDoesNotThrow(() -> limiter.acquire("1.1.1.1", "ana@x.com"));
    }

    @Test
    void blocksIpThatRequestsManyAccounts() {
        for (int i = 0; i < 5; i++) limiter.acquire("7.7.7.7", "user" + i + "@x.com");

        assertThrows(TooManyRequestsException.class, () -> limiter.acquire("7.7.7.7", "other@x.com"));
        assertDoesNotThrow(() -> limiter.acquire("8.8.8.8", "other@x.com"));
    }

    @Test
    void unlocksAfterLockTime() {
        for (int i = 0; i < 3; i++) limiter.acquire("1.1.1.1", "ana@x.com");
        clock.now = clock.now.plus(Duration.ofMinutes(15));
        assertDoesNotThrow(() -> limiter.acquire("2.2.2.2", "ana@x.com"));
    }

    @Test
    void emailQuotaStopsFloodingTheSameInbox() {
        for (int i = 0; i < 3; i++) assertTrue(limiter.tryConsumeEmail("ana@x.com"));
        assertFalse(limiter.tryConsumeEmail("ana@x.com"));
        assertTrue(limiter.tryConsumeEmail("outra@x.com"));
    }

    @Test
    void emailQuotaIsCaseInsensitive() {
        assertTrue(limiter.tryConsumeEmail("ana@x.com"));
        assertTrue(limiter.tryConsumeEmail("ANA@X.COM"));
        assertTrue(limiter.tryConsumeEmail(" ana@x.com "));
        assertFalse(limiter.tryConsumeEmail("ana@x.com"));
    }

    @Test
    void clearResetsEveryCounter() {
        for (int i = 0; i < 3; i++) {
            limiter.acquire("1.1.1.1", "ana@x.com");
            limiter.tryConsumeEmail("ana@x.com");
        }
        limiter.clear();

        assertDoesNotThrow(() -> limiter.acquire("1.1.1.1", "ana@x.com"));
        assertTrue(limiter.tryConsumeEmail("ana@x.com"));
    }
}
