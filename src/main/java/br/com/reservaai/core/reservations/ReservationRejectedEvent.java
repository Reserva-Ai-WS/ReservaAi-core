package br.com.reservaai.core.reservations;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Event published when a reservation is rejected during the approval flow.
 * Lets other modules, such as notification, react without
 * depending directly on the reservations' module.
 *
 * @param reservationId   the ID of the rejected reservation.
 * @param requesterId     the ID of the user who made the reservation.
 * @param resource        the reserved room location or device description.
 * @param startAt         when the reservation would start (America/Sao_Paulo).
 * @param rejectionReason the justification given by the approver; may be {@code null}.
 * @param origin        front-end address the approver was using; may be {@code null}.
 *
 * @since v1.0
 */
public record ReservationRejectedEvent(UUID reservationId, UUID requesterId, String resource,
                                       LocalDateTime startAt, String rejectionReason, String origin) {
}
