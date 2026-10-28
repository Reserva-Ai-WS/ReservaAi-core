package br.com.reservaai.core.reservations.internal.repository;

import br.com.reservaai.core.reservations.internal.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Reservation} persistence operations.
 * <p>
 * Provides the standard CRUD operations for reservations, identified by {@link UUID}.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {
}
