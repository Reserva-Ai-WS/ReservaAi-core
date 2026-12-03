package br.com.reservaai.core.room.internal.service;

import br.com.reservaai.core.room.internal.dto.RoomAvailabilityAlterationRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import br.com.reservaai.core.room.RoomApi;
import br.com.reservaai.core.room.RoomRemovalGuard;
import br.com.reservaai.core.room.RoomRemovedEvent;
import br.com.reservaai.core.room.RoomSummary;
import br.com.reservaai.core.room.internal.dto.RoomRequest;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.enums.RoomAvailability;
import br.com.reservaai.core.room.internal.mapper.RoomMapper;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import br.com.reservaai.core.shared.exceptions.ConflictException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service class responsible for managing room business logic and persistence operations.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@Service
@RequiredArgsConstructor
public class RoomService implements RoomApi {

    private final RoomRepository repository;
    private final RoomMapper mapper;
    private final List<RoomRemovalGuard> removalGuards;
    private final ApplicationEventPublisher events;

    /**
     * Finds a room by its unique identifier and returns a summarized view of its data.
     *
     * @param id Unique identifier of the room.
     * @return An {@link Optional} containing a {@link RoomSummary} with the room's id, capacity and location,
     *         or an empty {@link Optional} if no room is found with the given id.
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public Optional<RoomSummary> findById(UUID id) {
        return repository.findById(id)
                .map(r -> toSummary(r));
    }

    /**
     * Checks whether a room exists with the given identifier.
     *
     * @param id Unique identifier of the room.
     * @return {@code true} if a room with the given id exists, {@code false} otherwise.
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public boolean exists(UUID id) {
        return repository.existsById(id);
    }

    /**
     * Lists all rooms as summaries for use by other modules.
     *
     * @return the summaries of all registered rooms
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public List<RoomSummary> findAll() {
        return repository.findAll().stream()
                .map(r -> toSummary(r))
                .toList();
    }

    /**
     * Finds several rooms at once, in a single query, as summaries for use by other modules.
     *
     * @param ids the rooms' IDs
     * @return the summaries of the rooms found; IDs that do not exist are left out
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public List<RoomSummary> findAllByIds(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(ids).stream()
                .map(r -> toSummary(r))
                .toList();
    }

    /**
     * Registers a new room in the system after checking location uniqueness.
     *
     * @param requestDTO Payload containing room registration details.
     * @return {@link RoomResponse} containing details of the saved room.
     */
    @PreAuthorize("hasRole('WEG')")
    @Transactional
    public RoomResponse register(RoomRequest requestDTO){

        if (repository.existsByLocationIgnoreCase(requestDTO.location().trim())) {
            throw new ConflictException("Já existe uma sala cadastrada nesse local.");
        }

        Room room = mapper.toEntity(requestDTO);

        Room roomSave  = repository.save(room);

        return mapper.toResponse(roomSave);

    }

    /**
     * Lists all rooms registered in the system.
     *
     * @return the list of registered rooms
     */
    @PreAuthorize("hasAnyRole('WEG', 'MANAGEMENT', 'SENAI')")
    @Transactional(readOnly = true)
    public List<RoomResponse> listAll(){
        return mapper.toResponseList(repository.findAll());
    }

    /**
     * Removes a room from the system by its unique identifier.
     *
     * @param id Unique identifier of the room to remove.
     * @throws NotFoundException if the room does not exist
     * @throws org.springframework.web.server.ResponseStatusException HTTP 400 if the room has active reservations
     */
    @PreAuthorize("hasRole('WEG')")
    @Transactional
    public void removeRoom(UUID id){
        Room room = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("A sala que iria ser deletada não foi encontrada"));

        removalGuards.forEach(guard -> guard.ensureRoomCanBeRemoved(id));

        repository.delete(room);
        events.publishEvent(new RoomRemovedEvent(room.getId(), room.getLocation()));
    }

    @PreAuthorize("hasRole('WEG')")
    @Transactional
    public RoomResponse alterAvailability(UUID id, RoomAvailabilityAlterationRequest request) {
        Room room = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sala não foi encontrada!"));

        room.setAvailability(request.availability());

        Room saved = repository.save(room);

        return mapper.toResponse(saved);
    }
    private RoomSummary toSummary(Room room) {
        return new RoomSummary(room.getId(), room.getCapacity(), room.getLocation(),
                room.getAvailability() != RoomAvailability.UNAVAILABLE);
    }
}
