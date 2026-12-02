package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.enums.Decision;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Repository responsible for managing reservation decision persistence and retrieval.
 * <p>
 * Provides database operations for reservation decisions, including retrieving all decisions
 * associated with a specific reservation.
 * </p>
 *
 * @see ReservationDecision
 *
 * @author Enzo Venturi
 * @version v1.0
 */
public interface ReservationDecisionRepository extends JpaRepository<ReservationDecision, UUID> {
    List<ReservationDecision> findAllByReservation_Id(UUID reservationId);

    List<ReservationDecision> findAllByReservation_IdInAndDecision(Collection<UUID> reservationIds, Decision decision);

    /**
     * Deletes every decision attached to the reservations made by a user.
     *
     * @param requesterId the ID of the user who made the reservations
     */
    @Modifying
    @Query("delete from ReservationDecision d where d.reservation.id in "
            + "(select r.id from Reservation r where r.requesterId = :requesterId)")
    void deleteByRequester(@Param("requesterId") UUID requesterId);
}
