package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object representing the details of a reservation returned by the API.
 *
 * @param requesterId Unique identifier of the user who requested the reservation.
 * @param status      Current status of the reservation.
 * @param startAt     Date and time when the reservation starts.
 * @param endAt       Date and time when the reservation ends.
 * @param purpose     Purpose or reason for the reservation.
 * @param createdAt   Date and time when the reservation was created.
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Response payload containing reservation details")
public record ReservationResponse(

        UUID id,

        @Schema(
                description = "Unique identifier of the user who requested the reservation",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID requesterId,

        @Schema(
                description = "Current status of the reservation",
                example = "APPROVED",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Status status,

        UUID roomId,
        String roomName,
        String deviceCategory,
        int quantity,

        @Schema(
                description = "Date and time when the reservation starts",
                example = "2026-11-05T08:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        ZonedDateTime startAt,

        @Schema(
                description = "Date and time when the reservation ends",
                example = "2026-11-05T10:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        ZonedDateTime endAt,

        @Schema(
                description = "Purpose or reason for the reservation",
                example = "Team meeting",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String purpose,

        @Schema(
                description = "Date and time when the reservation was created",
                example = "2026-10-27T09:15:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        ZonedDateTime createdAt
) {
}