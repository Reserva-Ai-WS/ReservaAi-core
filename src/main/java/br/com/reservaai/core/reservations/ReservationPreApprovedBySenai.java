package br.com.reservaai.core.reservations;

import java.util.UUID;

public record ReservationPreApprovedBySenai(UUID reservationId, UUID requesterId, String resource,
                                            String loginUrl) {
}
