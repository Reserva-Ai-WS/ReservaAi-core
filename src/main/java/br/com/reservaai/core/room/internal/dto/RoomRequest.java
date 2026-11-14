package br.com.reservaai.core.room.internal.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Data Transfer Object for creating or updating a room.
 *
 * @param capacity Maximum seating or occupancy capacity of the room.
 * @param location Physical location or building designation for the room.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */
@Schema(description = "Request payload for room creation or update operations")
public record RoomRequest(

        @NotNull(message = "A capacidade é obrigatória")
        @Positive(message = "A capacidade deve ser maior que zero")
        @Schema(
                description = "Maximum seating or occupancy capacity of the room",
                example = "30",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer capacity,

        @NotBlank(message = "A localização é obrigatória")
        @Size(max = 255, message = "A localização deve ter no máximo 255 caracteres")
        @Schema(
                description = "Physical location or building designation for the room",
                example = "Bloco A, Sala 101",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String location
) {
}
