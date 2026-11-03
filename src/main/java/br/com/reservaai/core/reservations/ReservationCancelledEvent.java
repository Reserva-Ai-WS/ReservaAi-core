package br.com.reservaai.core.reservations;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a reservation is cancelled.
 * Lets other modules, such as notification, react without
 * depending directly on the reservations' module.
 *
 * @param userName the name of the user who made the reservation.
 * @param reservationDate the date of the reservation.
 * @param reservationId the ID of the cancelled reservation.
 * @param requesterId   the ID of the user who made the reservation.
 *
 * @since v1.0
 */
public record ReservationCancelledEvent (String userName, LocalDateTime reservationDate, UUID reservationId, UUID requesterId) {
}
