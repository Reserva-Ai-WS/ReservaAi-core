package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.entity.RevokedToken;
import br.com.reservaai.core.identity.internal.auth.repository.RevokedTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Keeps the ids of the tokens revoked by logout until they would expire anyway.
 * <p>
 * The revoked ids are persisted, so a logout is respected after a restart and by every instance.
 * </p>
 *
 * @since v1.0
 */
@Component
@RequiredArgsConstructor
public class TokenBlacklist {

    private final RevokedTokenRepository repository;

    /**
     * Revokes a token until its natural expiration and drops the ones already expired.
     *
     * @param tokenId   the JWT id (jti)
     * @param expiresAt when the token expires
     */
    @Transactional
    public void revoke(String tokenId, Instant expiresAt) {
        repository.deleteExpired(Instant.now());
        repository.save(new RevokedToken(tokenId, expiresAt));
    }

    /**
     * Tells whether the token was revoked.
     *
     * @param tokenId the JWT id (jti)
     * @return {@code true} if the token was revoked by a logout
     */
    @Transactional(readOnly = true)
    public boolean isRevoked(String tokenId) {
        return tokenId != null && repository.existsByTokenIdAndExpiresAtAfter(tokenId, Instant.now());
    }
}
