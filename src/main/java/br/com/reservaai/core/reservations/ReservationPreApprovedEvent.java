package br.com.reservaai.core.reservations;

import java.util.UUID;

/**
 * Event published when a room reservation is pre-approved by the Request Manager and moves
 * to the {@code PENDING_WEG} stage.
 * Lets other modules, such as notification, react without
 * depending directly on the reservations' module.
 *
 * @param reservationId the ID of the pre-approved reservation.
 * @param requesterId the ID of the user who made the reservation.
 * @param resource the reserved room location or device description.
 * @param origin front-end address the approver was using; may be {@code null}.
 */
public record ReservationPreApprovedEvent(UUID reservationId, UUID requesterId, String resource,
                                         String origin) {
}
