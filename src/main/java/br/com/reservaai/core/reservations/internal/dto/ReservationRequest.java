package br.com.reservaai.core.reservations.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object for creating a reservation request.
 *
 * @param roomId         the ID of the room
 * @param deviceCategory the category of the device
 * @param quantity       the number of devices
 * @param startAt        Date and time when the reservation starts.
 * @param endAt          Date and time when the reservation ends.
 * @param purpose        Purpose or reason for the reservation.
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Request payload for creating a reservation")
public record ReservationRequest(

        @Schema(
                description = "ID of the room",
                example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID roomId,

        @Schema(
                description = "Category of the device",
                example = "HEADPHONE",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String deviceCategory,

        @Positive(message = "A quantidade deve ser maior que zero")
        @Schema(
                description = "Number of devices",
                example = "5",
                minimum = "1",
                requiredMode = Schema.RequiredMode.REQUIRED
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
        @Size(max = 500, message = "A finalidade deve ter no máximo 500 caracteres")
        @Schema(
                description = "Purpose or reason for the reservation",
                example = "Team meeting",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String purpose
) {
}
