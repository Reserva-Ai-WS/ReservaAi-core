package br.com.reservaai.core.reservations;

import java.util.UUID;

public record ReservationCreatedEvent(UUID reservationId, UUID requesterId) {
}
