package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;

import java.time.ZonedDateTime;
import java.util.UUID;

public record ReservationDecisionResponse(
        UUID id,
        UUID reservationId,
        ApprovalStage stage,
        Decision decision,
        UUID decidedBy,
        ZonedDateTime decidedAt,
        String rejectionReason
) {
}
