package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.ReservationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object representing the details of a reservation returned by the API.
 *
 * @param id          the ID of the reservation.
 * @param requesterId Unique identifier of the user who requested the reservation.
 * @param status      Current status of the reservation.
 * @param roomId      the ID of the room.
 * @param roomName    the name of the room.
 * @param deviceCategory the category of the device.
 * @param quantity    the number of devices.
 * @param startAt     Date and time when the reservation starts.
 * @param endAt       Date and time when the reservation ends.
 * @param purpose     Purpose or reason for the reservation.
 * @param createdAt   Date and time when the reservation was created.
 * @param requesterName Name of the user who requested the reservation (filled in the review lists, otherwise {@code null}).
 * @param requesterRole Role label of the user who requested the reservation (filled in the review lists, otherwise {@code null}).
 * @param rejectionReason Justification provided when the reservation was rejected (filled when rejected, otherwise {@code null}).
 * @since v1.0
 * @author Murilo Heitor Joly
 */
@Schema(description = "Response payload containing reservation details")
public record ReservationResponse(

        @Schema(
                description = "Unique identifier of the reservation",
                example = "550e8400-e29b-41d4-a716-446655440000",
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
        ReservationStatus status,

        @Schema(
                description = "ID of the room",
                example = "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID roomId,

        @Schema(
                description = "Name of the room",
                example = "Sala 101",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String roomName,

        @Schema(
                description = "Category of the device",
                example = "HEADPHONE",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String deviceCategory,

        @Schema(
                description = "Number of devices",
                example = "5",
                minimum = "1",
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
        ZonedDateTime createdAt,

        @Schema(
                description = "Name of the user who requested the reservation",
                example = "Igor Rebolla",
                nullable = true
        )
        String requesterName,

        @Schema(
                description = "Role label of the user who requested the reservation",
                example = "SENAI",
                nullable = true
        )
        String requesterRole,

        @Schema(
                description = "Justification provided when the reservation was rejected",
                example = "Conflito com evento interno da WEG",
                nullable = true
        )
        String rejectionReason
) {
}