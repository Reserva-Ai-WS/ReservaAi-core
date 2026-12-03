package br.com.reservaai.core.identity.internal.auth.service;

import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps, in memory, the 6-digit codes sent by e-mail to recover a forgotten password.
 * <p>
 * A code lives for {@value #VALID_MINUTES} minutes, a new request replaces the previous one and
 * {@value #MAX_ATTEMPTS} wrong attempts invalidate it, so it cannot be guessed by brute force.
 * </p>
 */
@Component
public class PasswordResetCodes {

    static final long VALID_MINUTES = 10;
    static final int MAX_ATTEMPTS = 5;

    private record Entry(String code, Instant expiresAt, int attempts) {
    }

    private final Map<String, Entry> codes = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    /**
     * Generates a new code for the account, replacing any previous one.
     *
     * @param key the account identifier (its e-mail)
     * @return the 6-digit code
     */
    public String issue(String key) {
        Instant now = Instant.now();
        codes.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(now));
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(normalize(key), new Entry(code, now.plus(Duration.ofMinutes(VALID_MINUTES)), 0));
        return code;
    }

    /**
     * Checks the code without consuming it. A wrong code counts as an attempt.
     *
     * @param key  the account identifier (its e-mail)
     * @param code the code typed by the user
     * @return {@code true} if the code is valid
     */
    public boolean verify(String key, String code) {
        String k = normalize(key);
        Entry entry = codes.get(k);
        if (entry == null) {
            return false;
        }
        if (entry.expiresAt().isBefore(Instant.now())) {
            codes.remove(k);
            return false;
        }
        boolean ok = code != null && MessageDigest.isEqual(entry.code().getBytes(), code.getBytes());
        if (!ok) {
            if (entry.attempts() + 1 >= MAX_ATTEMPTS) {
                codes.remove(k);
            } else {
                codes.put(k, new Entry(entry.code(), entry.expiresAt(), entry.attempts() + 1));
            }
        }
        return ok;
    }

    /**
     * Discards the code of the account (used after the password is changed).
     *
     * @param key the account identifier (its e-mail)
     */
    public void consume(String key) {
        codes.remove(normalize(key));
    }

    private static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase();
    }
}
