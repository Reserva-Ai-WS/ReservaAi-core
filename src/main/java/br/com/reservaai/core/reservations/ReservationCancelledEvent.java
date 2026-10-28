package br.com.reservaai.core.reservations;

import java.util.UUID;

/**
 * Event published when a reservation is cancelled.
 * Lets other modules, such as notification, react without
 * depending directly on the reservations' module.
 *
 * @param reservationId the ID of the cancelled reservation
 * @param requesterId   the ID of the user who made the reservation
 *
 * @since v1.0
 */
public record ReservationCancelledEvent (UUID reservationId, UUID requesterId) {
}
