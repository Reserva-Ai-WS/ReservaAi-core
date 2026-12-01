package br.com.reservaai.core.reservations;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a reservation receives its final approval (status APPROVED).
 * Lets other modules, such as notification, react without
 * depending directly on the reservations' module.
 *
 * @param reservationId the ID of the approved reservation.
 * @param requesterId   the ID of the user who made the reservation.
 * @param resource      the reserved room location or device description.
 * @param startAt       when the reservation starts (America/Sao_Paulo).
 * @param endAt         when the reservation ends (America/Sao_Paulo).
 * @param origin        front-end address the approver was using; may be {@code null}.
 *
 * @since v1.0
 */
public record ReservationApprovedEvent(UUID reservationId, UUID requesterId, String resource,
                                       LocalDateTime startAt, LocalDateTime endAt, String origin) {
}
