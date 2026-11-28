package br.com.reservaai.core.room;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Room data shared with other modules.
 *
 * @param id       the room's ID
 * @param capacity the maximum number of people in the room
 * @param location where the room is located
 * @param available whether the room accepts new reservations
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public record RoomSummary(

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
                description = "Whether the room accepts new reservations",
                example = "true"
        )
        Boolean available
) {

    public RoomSummary(UUID id, Integer capacity, String location) {
        this(id, capacity, location, true);
    }

    public boolean isAvailable() {
        return available == null || available;
    }
}
