package br.com.reservaai.core.room.controller;

import br.com.reservaai.core.room.dto.RoomRequest;
import br.com.reservaai.core.room.dto.RoomResponse;
import br.com.reservaai.core.room.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * REST Controller responsible for managing room REST endpoints.
 * <p>
 * Provides operations to create, retrieve, and delete rooms in the system.
 * </p>
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */

@RestController
@RequestMapping("/api/v1/rooms")
@Tag(name = "Rooms", description = "Endpoints for managing system rooms")
public class RoomController {

    private final RoomService service;

    /**
     * Constructs a new {@code RoomController} with required dependencies.
     *
     * @param service Service responsible for room business logic.
     */
    public RoomController (RoomService service){
        this.service = service;
    }

    /**
     * Registers a new room in the system.
     *
     * @param requestDTO Payload containing details for creating a new room.
     * @return {@link ResponseEntity} containing the created {@link RoomResponse} and HTTP Location header.
     */
    @Operation(summary = "Register a new room", description = "Creates a new room record in the platform")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Room successfully registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "409", description = "Conflict: A room already exists at the given location")
    })
    @PostMapping("/register")
    public ResponseEntity<RoomResponse> register(@RequestBody @Valid RoomRequest requestDTO){
        RoomResponse responseDTO = service.register(requestDTO);

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();
        return ResponseEntity.created(uri).body(responseDTO);
    }

    /**
     * Removes a room from the database by its unique identifier.
     *
     * @param id Unique identifier of the room to be removed.
     * @return {@link ResponseEntity} with HTTP 204 No Content status.
     */
    @Operation(summary = "Remove room", description = "Deletes a room from the database by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Room successfully removed"),
            @ApiResponse(responseCode = "404", description = "Room not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeRoom(@PathVariable UUID id){
        service.removeRoom(id);
        return ResponseEntity.noContent().build();
    }
}
