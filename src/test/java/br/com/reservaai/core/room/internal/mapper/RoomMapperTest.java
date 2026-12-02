package br.com.reservaai.core.room.internal.mapper;

import br.com.reservaai.core.room.internal.dto.RoomRequest;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.enums.RoomAvailability;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests of {@link RoomMapper}.
 */
class RoomMapperTest {

    private final RoomMapper mapper = new RoomMapper();

    @Test
    @DisplayName("Should trim the location when mapping the request")
    void shouldTrimLocationWhenMappingTheRequest() {

        Room room = mapper.toEntity(new RoomRequest(20, "  Sala A  "));

        assertEquals("Sala A", room.getLocation());
    }

    @Test
    @DisplayName("Should map the availability to the response")
    void shouldMapAvailabilityToTheResponse() {

        Room room = Room.builder()
                .id(java.util.UUID.randomUUID())
                .capacity(20)
                .location("Sala A")
                .availability(RoomAvailability.UNAVAILABLE)
                .build();

        RoomResponse response = mapper.toResponse(room);

        assertEquals(RoomAvailability.UNAVAILABLE, response.availability());
    }
}
