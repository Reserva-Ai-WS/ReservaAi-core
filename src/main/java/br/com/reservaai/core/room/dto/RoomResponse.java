package br.com.reservaai.core.room.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * Data Transfer Object for returning room details.
 *
 * @param id       Unique identifier of the room.
 * @param capacity Maximum seating capacity of the room.
 * @param location Physical location or designation of the room.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Schema(description = "Response payload containing room details")
public record RoomResponse(

        @Schema(
                name = "Identificador da Sala",
                example = "1"
        )
        UUID id,

        @Schema(
                name = "Capacidade da Sala",
                example = "200"
        )
        Integer capacity,

        @Schema(
                name = "Localização da Sala",
                example = "A direita do banheiro"
        )
        String location
) {
}
