package br.com.reservaai.core.room.internal.dto;

import br.com.reservaai.core.room.internal.enums.RoomAvailability;

public record RoomAvailabilityAlterationRequest(
        RoomAvailability availability
) {
}
