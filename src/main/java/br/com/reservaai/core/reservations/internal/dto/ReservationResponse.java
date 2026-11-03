package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object representing the details of a reservation returned by the API.
 *
 * @param id             Unique identifier of the reservation.
 * @param requesterId    Unique identifier of the user who requested the reservation.
 * @param status         Current status of the reservation.
 * @param roomId         Unique identifier of the reserved room, if applicable.
 * @param roomName       Name of the reserved room, if applicable.
 * @param deviceCategory Category of the reserved device, if applicable.
 * @param quantity       Number of devices reserved, or one for a room reservation.
 * @param startAt        Date and time when the reservation starts.
 * @param endAt          Date and time when the reservation ends.
 * @param purpose        Purpose or reason for the reservation.
 * @param createdAt      Date and time when the reservation was created.
 *
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Response payload containing reservation details")
public record ReservationResponse(

        @Schema(
                description = "Unique identifier of the reservation",
                example = "8c4f0d8a-3f4a-4b7c-9a2d-6e1f5c8b0a12",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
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

        @Schema(
                description = "Unique identifier of the reserved room; null for device reservations",
                example = "7b2c8d90-1234-4567-8901-234567890abc"
        )
        UUID roomId,

        @Schema(
                description = "Name of the reserved room; null for device reservations",
                example = "Meeting Room A"
        )
        String roomName,

        @Schema(
                description = "Category of the reserved device; null for room reservations",
                example = "TABLET"
        )
        String deviceCategory,

        @Schema(
                description = "Number of devices reserved; room reservations have a quantity of one",
                example = "2",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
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