package br.com.reservaai.core.reservations.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object for creating a reservation request.
 *
 * @param startAt Date and time when the reservation starts.
 * @param endAt   Date and time when the reservation ends.
 * @param purpose Purpose or reason for the reservation.
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Request payload for creating a reservation")
public record ReservationRequest(

        UUID roomId,
        String deviceCategory,
        Integer quantity,

        @NotNull(message = "A data e hora de início são obrigatórias")
        @Future(message = "A data e hora de início devem ser futuras")
        @Schema(
                description = "Date and time when the reservation starts",
                example = "2026-11-05T08:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        ZonedDateTime startAt,

        @NotNull(message = "A data e hora de término são obrigatórias")
        @Schema(
                description = "Date and time when the reservation ends",
                example = "2026-11-05T10:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        ZonedDateTime endAt,

        @NotBlank(message = "A finalidade da reserva é obrigatória")
        @Schema(
                description = "Purpose or reason for the reservation",
                example = "Team meeting",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String purpose
) {
}
