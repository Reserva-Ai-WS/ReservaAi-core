package br.com.reservaai.core.room.internal.dto;

import br.com.reservaai.core.room.internal.enums.RoomAvailability;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Data Transfer Object for updating a room's availability status.
 *
 * @param availability New availability status for the room.
 */
@Schema(description = "Request payload for updating room availability")
public record RoomAvailabilityAlterationRequest(
        @NotNull(message = "A disponibilidade é obrigatória")
        @Schema(
                description = "New availability status for the room",
                example = "UNAVAILABLE",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        RoomAvailability availability
) {
}
