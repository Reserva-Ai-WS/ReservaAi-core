package br.com.reservaai.core.identity.internal.auth.repository;

import br.com.reservaai.core.identity.internal.auth.entity.AttemptWindow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * Repository for the persisted authentication rate-limit counters.
 *
 * @since v1.0
 */
@Repository
public interface AttemptWindowRepository extends JpaRepository<AttemptWindow, String> {

    /**
     * Drops every counter whose window or block has already finished.
     *
     * @param now the instant used for the comparison
     * @return the number of deleted counters
     */
    @Modifying
    @Query("delete from AttemptWindow w where coalesce(w.blockedUntil, w.windowEnd) < :now")
    int deleteExpired(@Param("now") Instant now);
}
