package br.com.reservaai.core.room.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Data Transfer Object for creating or updating a room request.
 *
 * @param capacity Maximum seating or occupancy capacity of the room.
 * @param location Physical location or building designation for the room.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Schema(description = "Request payload for room creation or update operations")
public record RoomRequest (
        @NotBlank(message = "A capacity é obrigatória")
        Integer capacity,

        @NotBlank(message = "A location é obrigatória")
        String location
) {
}
