package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
