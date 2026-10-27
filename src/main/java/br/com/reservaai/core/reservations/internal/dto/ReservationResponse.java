package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.Status;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Data Transfer Object representing the details of a reservation returned by the API.
 *
 * @param requesterId Unique identifier of the user who requested the reservation.
 * @param approvedBy  Unique identifier of the user who approved the reservation, if applicable.
 * @param status      Current status of the reservation.
 * @param startAt     Date and time when the reservation starts.
 * @param endAt       Date and time when the reservation ends.
 * @param purpose     Purpose or reason for the reservation.
 * @param approvedAt  Date and time when the reservation was approved, if applicable.
 * @param createdAt   Date and time when the reservation was created.
 * @param updatedAt   Date and time when the reservation was last updated.
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Response payload containing reservation details")
public record ReservationResponse(

        @Schema(
                description = "Unique identifier of the user who requested the reservation",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID requesterId,

        @Schema(
                description = "Unique identifier of the user who approved the reservation; null if not yet approved",
                example = "7b2c8d90-1234-4567-8901-234567890abc",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED
        )
        UUID approvedBy,

        @Schema(
                description = "Current status of the reservation",
                example = "APPROVED",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Status status,

        @Schema(
                description = "Date and time when the reservation starts",
                example = "2026-11-05T08:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime startAt,

        @Schema(
                description = "Date and time when the reservation ends",
                example = "2026-11-05T10:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime endAt,

        @Schema(
                description = "Purpose or reason for the reservation",
                example = "Team meeting",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String purpose,

        @Schema(
                description = "Date and time when the reservation was approved; null if not yet approved",
                example = "2026-11-01T14:30:00",
                requiredMode = Schema.RequiredMode.NOT_REQUIRED
        )
        LocalDateTime approvedAt,

        @Schema(
                description = "Date and time when the reservation was created",
                example = "2026-10-27T09:15:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime createdAt,

        @Schema(
                description = "Date and time when the reservation was last updated",
                example = "2026-10-27T10:00:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime updatedAt

) {
}