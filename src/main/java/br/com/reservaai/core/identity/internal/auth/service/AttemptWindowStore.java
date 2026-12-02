package br.com.reservaai.core.identity.internal.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/**
 * Fixed-window counter store shared by the authentication rate limiters.
 * <p>
 * Implementations must persist the counters so the limits survive restarts and work across
 * instances.
 * </p>
 *
 * @since v1.0
 */
interface AttemptWindowStore {

    /**
     * Returns the current instant according to the store's clock.
     *
     * @return the current instant
     */
    Instant now();

    /**
     * Returns how many seconds remain until the key is unblocked.
     *
     * @param key the counter key
     * @param now the current instant
     * @return the remaining seconds, or {@code 0} when the key is not blocked
     */
    long remainingSeconds(String key, Instant now);

    /**
     * Counts one attempt for the key, starting a new window when the current one has finished.
     *
     * @param key    the counter key
     * @param max    attempts allowed before the key is blocked
     * @param now    the current instant
     * @param window the duration of the window and of the block
     */
    void record(String key, int max, Instant now, Duration window);

    /**
     * Counts one attempt for the key and tells whether it is allowed.
     *
     * @param key    the counter key
     * @param max    attempts allowed before the key is blocked
     * @param now    the current instant
     * @param window the duration of the window and of the block
     * @return {@code true} when the attempt is allowed
     */
    boolean tryConsume(String key, int max, Instant now, Duration window);

    /**
     * Removes the counter of the key.
     *
     * @param key the counter key
     */
    void remove(String key);

    /**
     * Removes every counter (intended for test isolation).
     */
    void clear();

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
