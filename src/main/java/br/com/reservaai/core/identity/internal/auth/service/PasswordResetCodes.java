package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.entity.PasswordResetCode;
import br.com.reservaai.core.identity.internal.auth.repository.PasswordResetCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/**
 * Keeps the 6-digit codes sent by e-mail to recover a forgotten password.
 * <p>
 * The codes are persisted, so a recovery that starts before a restart can still finish afterwards
 * and the flow works when several instances share the database. A code lives for
 * {@value #VALID_MINUTES} minutes, a new request replaces the previous one and
 * {@value #MAX_ATTEMPTS} wrong attempts invalidate it, so it cannot be guessed by brute force.
 * </p>
 *
 * @since v1.0
 */
@Component
@RequiredArgsConstructor
public class PasswordResetCodes {

    static final long VALID_MINUTES = 10;
    static final int MAX_ATTEMPTS = 5;

    private final PasswordResetCodeRepository repository;
    private final SecureRandom random = new SecureRandom();

    /**
     * Generates a new code for the account, replacing any previous one.
     *
     * @param key the account identifier (its e-mail)
     * @return the 6-digit code
     */
    @Transactional
    public String issue(String key) {
        Instant now = Instant.now();
        repository.deleteExpired(now);
        String code = String.format("%06d", random.nextInt(1_000_000));
        repository.save(new PasswordResetCode(
                normalize(key), code, now.plus(Duration.ofMinutes(VALID_MINUTES)), 0));
        return code;
    }

    /**
     * Checks the code without consuming it. A wrong code counts as an attempt.
     *
     * @param key  the account identifier (its e-mail)
     * @param code the code typed by the user
     * @return {@code true} if the code is valid
     */
    @Transactional
    public boolean verify(String key, String code) {
        String accountKey = normalize(key);
        Instant now = Instant.now();
        PasswordResetCode entry = repository.findById(accountKey).orElse(null);
        if (entry == null) {
            return false;
        }
        if (entry.getExpiresAt().isBefore(now)) {
            repository.delete(entry);
            return false;
        }
        boolean ok = code != null && MessageDigest.isEqual(entry.getCode().getBytes(), code.getBytes());
        if (!ok) {
            if (entry.getAttempts() + 1 >= MAX_ATTEMPTS) {
                repository.delete(entry);
            } else {
                entry.setAttempts(entry.getAttempts() + 1);
                repository.save(entry);
            }
        }
        return ok;
    }

    /**
     * Discards the code of the account (used after the password is changed).
     *
     * @param key the account identifier (its e-mail)
     */
    @Transactional
    public void consume(String key) {
        repository.findById(normalize(key)).ifPresent(repository::delete);
    }

    private static String normalize(String key) {
        return key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
    }
}
