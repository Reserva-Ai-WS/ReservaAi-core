package br.com.reservaai.core.reservations.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.UUID;
import jakarta.validation.constraints.Positive;

/**
 * Data Transfer Object for creating a reservation request.
 *
 * @param roomId        Unique identifier of the room to be reserved, if applicable.
 * @param deviceCategory Category of the device to be reserved, if applicable.
 * @param quantity      Number of devices requested, if applicable.
 * @param startAt       Date and time when the reservation starts.
 * @param endAt         Date and time when the reservation ends.
 * @param purpose       Purpose or reason for the reservation.
 *
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Request payload for creating a reservation")
public record ReservationRequest(

        @Schema(
                description = "Unique identifier of the room to be reserved",
                example = "550e8400-e29b-41d4-a716-446655440000"
        )
        UUID roomId,

        @Schema(
                description = "Category of the device to be reserved",
                example = "TABLET"
        )
        String deviceCategory,

        @Positive(message = "A quantidade deve ser maior que zero")
        @Schema(
                description = "Number of devices requested",
                example = "2"
        )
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
