package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.shared.exceptions.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Limits the wrong-password attempts at the login (brute force protection).
 * <p>
 * Two counters are kept, both in the shared store:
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
 *
 * @since v1.0
 */
@Component
public class LoginAttemptLimiter {

    private final AttemptWindowStore store;
    private final int maxPerAccount;
    private final int maxPerIp;
    private final Duration lockTime;

    /**
     * Creates the limiter with the limits read from the configuration.
     *
     * @param maxPerAccount wrong attempts allowed per account before it is locked
     * @param maxPerIp      wrong attempts allowed per IP address before it is blocked
     * @param lockMinutes   minutes of the counting window and of the block
     * @param store         the shared attempt-window store
     */
    @Autowired
    public LoginAttemptLimiter(
            @Value("${security.login.max-attempts-per-account:5}") int maxPerAccount,
            @Value("${security.login.max-attempts-per-ip:20}") int maxPerIp,
            @Value("${security.login.lock-minutes:15}") long lockMinutes,
            AttemptWindowStore store) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.lockTime = Duration.ofMinutes(lockMinutes);
        this.store = store;
    }

    LoginAttemptLimiter(int maxPerAccount, int maxPerIp, Duration lockTime, AttemptWindowStore store) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.lockTime = lockTime;
        this.store = store;
    }

    /**
     * Refuses the attempt when the account or the address is blocked.
     *
     * @param ip       the client address
     * @param username the e-mail or registration typed by the client
     * @throws TooManyRequestsException if the account or the address is blocked (HTTP 429)
     */
    public void checkAllowed(String ip, String username) {
        Instant now = store.now();
        long wait = Math.max(
                store.remainingSeconds(AttemptWindowStore.accountKey(username), now),
                store.remainingSeconds(AttemptWindowStore.ipKey(ip), now));
        if (wait > 0) {
            throw new TooManyRequestsException(
                    "Muitas tentativas de acesso. Tente novamente em " + AttemptWindowStore.minutes(wait) + " minuto(s).",
                    wait);
        }
    }

    /**
     * Counts a wrong attempt for the account and for the address.
     *
     * @param ip       the client address
     * @param username the e-mail or registration typed by the client
     */
    public void recordFailure(String ip, String username) {
        Instant now = store.now();
        store.record(AttemptWindowStore.accountKey(username), maxPerAccount, now, lockTime);
        store.record(AttemptWindowStore.ipKey(ip), maxPerIp, now, lockTime);
    }

    /**
     * Clears the counter of the account after a correct login.
     *
     * @param username the e-mail or registration typed by the client
     */
    public void recordSuccess(String username) {
        store.remove(AttemptWindowStore.accountKey(username));
    }
}
