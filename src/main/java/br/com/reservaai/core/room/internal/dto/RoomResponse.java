package br.com.reservaai.core.room.internal.dto;

import br.com.reservaai.core.room.internal.enums.RoomAvailability;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Data Transfer Object representing the details of a room returned by the API.
 *
 * @param id Unique identifier assigned to the room.
 * @param capacity Maximum number of people the room can accommodate.
 * @param location Physical location or building designation where the room is located.
 * @param availability Whether the room is available or unavailable for reservations.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Schema(description = "Response payload containing room details")
public record RoomResponse(

        @Schema(
                description = "Unique identifier assigned to the room",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID id,

        @Schema(
                description = "Maximum number of people the room can accommodate",
                example = "20",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer capacity,

        @Schema(
                description = "Physical location or building designation where the room is located",
                example = "Building A, Room 101",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String location,

        @Schema(
                description = "Whether the room is available or unavailable for reservations",
                example = "AVAILABLE",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        RoomAvailability availability
) {
}
