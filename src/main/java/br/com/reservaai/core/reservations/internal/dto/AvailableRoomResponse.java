package br.com.reservaai.core.reservations.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * A room that is free for the requested period.
 *
 * @param id       Unique identifier of the room.
 * @param location Human readable location/name of the room.
 */
@Schema(description = "Room available for the requested period")
public record AvailableRoomResponse(
        @Schema(
                description = "Unique identifier of the room",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID id,

        @Schema(
                description = "Human readable location/name of the room",
                example = "Building A, Room 101",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String location
) {
}
