package br.com.reservaai.core.identity.internal.auth.repository;

import br.com.reservaai.core.identity.internal.auth.entity.PasswordResetCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * Repository for the password-reset codes.
 *
 * @since v1.0
 */
@Repository
public interface PasswordResetCodeRepository extends JpaRepository<PasswordResetCode, String> {

    /**
     * Drops every reset code that has already expired.
     *
     * @param now the instant used for the comparison
     * @return the number of deleted codes
     */
    @Modifying
    @Query("delete from PasswordResetCode c where c.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
