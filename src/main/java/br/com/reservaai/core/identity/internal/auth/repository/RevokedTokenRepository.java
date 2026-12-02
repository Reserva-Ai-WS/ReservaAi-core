package br.com.reservaai.core.identity.internal.auth.repository;

import br.com.reservaai.core.identity.internal.auth.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * Repository for the revoked JWT ids.
 *
 * @since v1.0
 */
@Repository
public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {

    /**
     * Drops every revoked token that would already have expired.
     *
     * @param now the instant used for the comparison
     * @return the number of deleted tokens
     */
    @Modifying
    @Query("delete from RevokedToken t where t.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);

    /**
     * Tells whether the token is revoked and still within its original lifetime.
     *
     * @param tokenId the JWT id (jti)
     * @param now     the instant used for the comparison
     * @return {@code true} if the token was revoked and has not expired yet
     */
    boolean existsByTokenIdAndExpiresAtAfter(String tokenId, Instant now);
}
