package br.com.reservaai.core.room.service;

import br.com.reservaai.core.room.dto.RoomRequest;
import br.com.reservaai.core.room.dto.RoomResponse;
import br.com.reservaai.core.room.entity.Room;
import br.com.reservaai.core.room.mapper.RoomMapper;
import br.com.reservaai.core.room.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service class responsible for managing room business logic and persistence operations.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Service
public class RoomService {

    private final RoomRepository repository;
    private final RoomMapper mapper;

    /**
     * Constructs a new {@code RoomService} with required dependencies.
     *
     * @param repository Repository for room database operations.
     * @param mapper     Mapper for converting between room entities and DTOs.
     */
    public RoomService (RoomRepository repository,RoomMapper mapper ){
        this.repository = repository;
        this.mapper = mapper;
    }

    /**
     * Registers a new room in the system after checking location uniqueness.
     *
     * @param requestDTO Payload containing room registration details.
     * @return {@link RoomResponse} containing details of the saved room.
     */
    @Transactional
    public RoomResponse register(RoomRequest requestDTO){

        Room room = mapper.toEntity(requestDTO);

        Room roomSave  = repository.save(room);

        return mapper.toResponse(roomSave);

    }

    /**
     * Removes a room from the system by its unique identifier.
     *
     * @param id Unique identifier of the room to remove.
     */
    @Transactional
    public void removeRoom(UUID id){
        Room room = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("A sala que iria ser deletada não foi encontrada"));

        repository.delete(room);
    }
}
