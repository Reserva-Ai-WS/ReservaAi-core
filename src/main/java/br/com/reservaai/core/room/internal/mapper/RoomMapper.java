package br.com.reservaai.core.room.internal.mapper;

import br.com.reservaai.core.room.internal.dto.RoomRequest;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.entity.Room;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper component responsible for converting between {@link Room} entities
 * and their corresponding Data Transfer Objects ({@link RoomRequest}, {@link RoomResponse}).
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Component
public class RoomMapper {

    /**
     * Converts a {@link RoomRequest} DTO into a {@link Room} entity.
     *
     * @param request Payload containing room creation or update details.
     * @return {@link Room} entity mapped from the request, or {@code null} if request is null.
     */
    public Room toEntity(RoomRequest request){

        return Room.builder()
                .capacity(request.capacity())
                .location(request.location().trim())
                .build();
    }

    /**
     * Converts a {@link Room} entity into a {@link RoomResponse} DTO.
     *
     * @param room The {@link Room} entity to convert.
     * @return {@link RoomResponse} containing room details, or {@code null} if room is null.
     */
    public RoomResponse toResponse(Room room){

        return new RoomResponse(
                room.getId(),
                room.getCapacity(),
                room.getLocation(),
                room.getAvailability()
        );
    }

    /**
     * Converts a list of {@link Room} entities into a list of {@link RoomResponse} DTOs.
     *
     * @param rooms List of {@link Room} entities.
     * @return List of mapped {@link RoomResponse} DTOs, or an empty list if input is null or empty.
     */
    public List<RoomResponse> toResponseList (List<Room> rooms){

        return rooms.stream()
                .map(this::toResponse)
                .toList();
    }
}
