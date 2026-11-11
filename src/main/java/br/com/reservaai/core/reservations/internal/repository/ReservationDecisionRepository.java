package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReservationDecisionRepository extends JpaRepository<ReservationDecision, UUID> {
    List<ReservationDecision> findAllByReservation_Id(UUID reservationId);
}
