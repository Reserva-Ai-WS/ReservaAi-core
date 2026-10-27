package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.internal.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
}
