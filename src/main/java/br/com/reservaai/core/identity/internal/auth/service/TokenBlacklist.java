package br.com.reservaai.core.identity.internal.auth.service;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the ids of the tokens revoked by logout until they would expire anyway.
 */
@Component
public class TokenBlacklist {

    private final Map<String, Instant> revoked = new ConcurrentHashMap<>();

    /**
     * Revokes a token until its natural expiration and drops the ones already expired.
     *
     * @param tokenId   the JWT id (jti)
     * @param expiresAt when the token expires
     */
    public void revoke(String tokenId, Instant expiresAt) {
        Instant now = Instant.now();
        revoked.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
        revoked.put(tokenId, expiresAt);
    }

    /**
     * Tells whether the token was revoked.
     *
     * @param tokenId the JWT id (jti)
     * @return {@code true} if the token was revoked by a logout
     */
    public boolean isRevoked(String tokenId) {
        return tokenId != null && revoked.containsKey(tokenId);
    }
}