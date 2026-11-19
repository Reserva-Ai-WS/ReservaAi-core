package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.shared.exceptions.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limits the wrong-password attempts at the login (brute force protection).
 * <p>
 * Two counters are kept, both in memory:
 * </p>
 * <ul>
 *   <li><b>per account</b>: after {@code maxPerAccount} failures the account stops accepting login attempts
 *       for the lock time, whoever sends them, so a password cannot be guessed;</li>
 *   <li><b>per IP address</b>: after {@code maxPerIp} failures the address is blocked for the lock time, which
 *       stops one machine from trying many accounts (password spraying).</li>
 * </ul>
 * <p>
 * A failure is only counted inside a window of {@code lockMinutes}; a successful login clears the account
 * counter. While blocked, even the right password is refused with HTTP 429.
 * </p>
 * <p>
 * Limits: the counters live in this instance only (they are lost when the server restarts and are not shared
 * between several instances).
 * </p>
 *
 * @since v1.0
 */
@Component
public class LoginAttemptLimiter {

    private static final int MAX_KEYS = 50_000;

    private static final class Counter {
        int failures;
        Instant windowEnd;
        Instant blockedUntil;
    }

    private final Map<String, Counter> counters = new ConcurrentHashMap<>();
    private final int maxPerAccount;
    private final int maxPerIp;
    private final Duration lockTime;
    private final Clock clock;

    /**
     * Creates the limiter with the limits read from the configuration.
     *
     * @param maxPerAccount wrong attempts allowed per account before it is locked
     * @param maxPerIp      wrong attempts allowed per IP address before it is blocked
     * @param lockMinutes   minutes of the counting window and of the block
     */
    @Autowired
    public LoginAttemptLimiter(
            @Value("${security.login.max-attempts-per-account:5}") int maxPerAccount,
            @Value("${security.login.max-attempts-per-ip:20}") int maxPerIp,
            @Value("${security.login.lock-minutes:15}") long lockMinutes) {
        this(maxPerAccount, maxPerIp, Duration.ofMinutes(lockMinutes), Clock.systemUTC());
    }

    LoginAttemptLimiter(int maxPerAccount, int maxPerIp, Duration lockTime, Clock clock) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.lockTime = lockTime;
        this.clock = clock;
    }

    /**
     * Refuses the attempt when the account or the address is blocked.
     *
     * @param ip       the client address
     * @param username the e-mail or registration typed by the client
     * @throws TooManyRequestsException if the account or the address is blocked (HTTP 429)
     */
    public void checkAllowed(String ip, String username) {
        Instant now = clock.instant();
        long wait = Math.max(remaining(accountKey(username), now), remaining(ipKey(ip), now));
        if (wait > 0) {
            throw new TooManyRequestsException(
                    "Muitas tentativas de acesso. Tente novamente em " + minutes(wait) + " minuto(s).", wait);
        }
    }

    /**
     * Counts a wrong attempt for the account and for the address.
     *
     * @param ip       the client address
     * @param username the e-mail or registration typed by the client
     */
    public void recordFailure(String ip, String username) {
        Instant now = clock.instant();
        if (counters.size() > MAX_KEYS) {
            counters.entrySet().removeIf(e -> expired(e.getValue(), now));
        }
        fail(accountKey(username), maxPerAccount, now);
        fail(ipKey(ip), maxPerIp, now);
    }

    /**
     * Clears the counter of the account after a correct login.
     *
     * @param username the e-mail or registration typed by the client
     */
    public void recordSuccess(String username) {
        counters.remove(accountKey(username));
    }

    private void fail(String key, int max, Instant now) {
        counters.compute(key, (k, c) -> {
            if (c == null || expired(c, now)) {
                c = new Counter();
                c.windowEnd = now.plus(lockTime);
            }
            if (c.blockedUntil == null && ++c.failures >= max) {
                c.blockedUntil = now.plus(lockTime);
            }
            return c;
        });
    }

    private long remaining(String key, Instant now) {
        Counter c = counters.get(key);
        if (c == null || c.blockedUntil == null || !c.blockedUntil.isAfter(now)) {
            return 0;
        }
        return Math.max(1, Duration.between(now, c.blockedUntil).toSeconds());
    }

    private boolean expired(Counter c, Instant now) {
        Instant end = c.blockedUntil != null ? c.blockedUntil : c.windowEnd;
        return end != null && !end.isAfter(now);
    }

    private static long minutes(long seconds) {
        return Math.max(1, (seconds + 59) / 60);
    }

    private static String accountKey(String username) {
        return "u:" + (username == null ? "" : username.trim().toLowerCase(Locale.ROOT));
    }

    private static String ipKey(String ip) {
        return "ip:" + (ip == null ? "" : ip.trim());
    }
}
