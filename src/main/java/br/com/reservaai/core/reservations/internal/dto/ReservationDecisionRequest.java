package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Data Transfer Object for submitting a reservation approval or rejection decision.
 *
 * @param stage    Ignored by the server; the stage is taken from the current status of the reservation.
 * @param decision Decision to be applied to the reservation (APPROVED or REJECTED).
 * @author Enzo Venturi
 * @since v1.0
 */
@Schema(description = "Request payload for deciding a reservation")
public record ReservationDecisionRequest(

        @Schema(
                description = "Ignored by the server: the stage is taken from the current status of the reservation",
                example = "MANAGEMENT",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED
        )
        ApprovalStage stage,

        @NotNull(message = "A decisão é obrigatória")
        @Schema(
                description = "Decision to be applied to the reservation",
                example = "APPROVED",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Decision decision,

        @Size(max = 500, message = "O motivo deve ter no máximo 500 caracteres")
        String rejectionReason
) {}