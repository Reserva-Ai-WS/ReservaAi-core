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
public record AvailableRoomResponse(UUID id, String location) {
}
