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
 * @param origin        front-end address of whoever cancelled; may be {@code null}.
 *
 * @since v1.0
 */
public record ReservationCancelledEvent (String userName, LocalDateTime reservationDate, UUID reservationId, UUID requesterId,
                                         String origin) {

    /** Event without the front-end origin, so the e-mail link uses the default address. */
    public ReservationCancelledEvent(String userName, LocalDateTime reservationDate, UUID reservationId, UUID requesterId) {
        this(userName, reservationDate, reservationId, requesterId, null);
    }
}
