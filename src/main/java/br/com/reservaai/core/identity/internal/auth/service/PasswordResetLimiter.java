package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.shared.exceptions.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Limits password reset requests ("forgot my password") per account identifier,
 * per IP address, and per resolved account e-mail to prevent inbox flooding.
 * <p>
 * The counters are kept in the shared store, so the limits survive restarts and work across
 * instances.
 * </p>
 *
 * @since v1.0
 */
@Component
public class PasswordResetLimiter {

    private final AttemptWindowStore store;
    private final int maxPerAccount;
    private final int maxPerIp;
    private final Duration lockTime;

    @Autowired
    public PasswordResetLimiter(
            @Value("${security.password-reset.max-requests-per-account:3}") int maxPerAccount,
            @Value("${security.password-reset.max-requests-per-ip:10}") int maxPerIp,
            @Value("${security.password-reset.lock-minutes:15}") long lockMinutes,
            AttemptWindowStore store) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.lockTime = Duration.ofMinutes(lockMinutes);
        this.store = store;
    }

    PasswordResetLimiter(int maxPerAccount, int maxPerIp, Duration lockTime, AttemptWindowStore store) {
        this.maxPerAccount = maxPerAccount;
        this.maxPerIp = maxPerIp;
        this.lockTime = lockTime;
        this.store = store;
    }

    /**
     * Checks whether a password reset request from {@code ip} for {@code username}
     * is allowed and records the request against both quotas.
     *
     * @param ip       the client IP address
     * @param username the e-mail or registration submitted in the request
     * @throws TooManyRequestsException if either quota has been exhausted (HTTP 429)
     */
    public void acquire(String ip, String username) {
        Instant now = store.now();
        String accountKey = AttemptWindowStore.accountKey(username);
        String ipKey = AttemptWindowStore.ipKey(ip);

        long wait = Math.max(store.remainingSeconds(accountKey, now), store.remainingSeconds(ipKey, now));
        if (wait > 0) {
            throw new TooManyRequestsException(
                    "Muitas solicitações de recuperação de senha. Tente novamente em "
                            + AttemptWindowStore.minutes(wait) + " minuto(s).",
                    wait);
        }

        store.record(accountKey, maxPerAccount, now, lockTime);
        store.record(ipKey, maxPerIp, now, lockTime);
    }

    /**
     * Enforces the per-account quota on the resolved e-mail address so alternating
     * between e-mail and registration cannot flood the same inbox.
     *
     * @param email the user's e-mail address
     * @return {@code true} if an e-mail may still be sent in the current window
     */
    public boolean tryConsumeEmail(String email) {
        return store.tryConsume(AttemptWindowStore.emailKey(email), maxPerAccount, store.now(), lockTime);
    }

    /**
     * Clears all recorded counters (intended for test isolation).
     */
    public void clear() {
        store.clear();
    }
}
