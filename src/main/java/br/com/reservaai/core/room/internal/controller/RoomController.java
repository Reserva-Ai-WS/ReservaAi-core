package br.com.reservaai.core.room.internal.controller;

import br.com.reservaai.core.room.internal.dto.RoomAvailabilityAlterationRequest;
import br.com.reservaai.core.room.internal.dto.RoomRequest;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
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
@RequiredArgsConstructor
@RequestMapping("/api/v1/rooms")
@Tag(name = "Rooms", description = "Endpoints for managing system rooms")
public class RoomController {

    private final RoomService service;

    /**
     * Registers a new room in the system.
     *
     * @param requestDTO the information required to register the room
     * @return a response containing the registered room and HTTP status 201
     */
    @Operation(
            summary = "Register a new room",
            description = "Creates a new room using the information provided in the request body."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Room successfully registered"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data"
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "A room with conflicting data already exists"
            )
    })
    @PostMapping("/register")
    public ResponseEntity<RoomResponse> register(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Room information required for registration",
                    required = true
            )
            @RequestBody @Valid RoomRequest requestDTO
    ) {
        RoomResponse responseDTO = service.register(requestDTO);

        URI uri = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();
        return ResponseEntity.created(uri).body(responseDTO);
    }

    /**
     * Lists all rooms registered in the system.
     *
     * @return a response containing the list of rooms and HTTP status 200
     */
    @Operation(
            summary = "List rooms",
            description = "Returns all rooms registered in the system."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Rooms successfully listed"
            )
    })
    @GetMapping
    public ResponseEntity<List<RoomResponse>> listAll() {
        return ResponseEntity.ok(service.listAll());
    }

    /**
     * Removes an existing room from the system.
     *
     * @param id the unique identifier of the room to be removed
     * @return an empty response with HTTP status 204 if the room is removed
     */
    @Operation(
            summary = "Remove a room",
            description = "Removes an existing room using its unique identifier."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "Room successfully removed"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "The room has active reservations and cannot be removed"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Room not found"
            )
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeRoom(
            @Parameter(
                    description = "Unique identifier of the room to be removed",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id
    ) {
        service.removeRoom(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Updates the availability status of an existing room.
     *
     * @param id      the unique identifier of the room to update
     * @param request the payload containing the new availability status
     * @return the updated room with HTTP status 200
     */
    @Operation(
            summary = "Update room availability",
            description = "Updates whether a room is available or unavailable for reservations."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Room availability successfully updated"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request data"
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User is not authorized to change room availability"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Room not found"
            )
    })
    @PatchMapping("/{id}/availability")
    public ResponseEntity<RoomResponse> alterAvailability(
            @Parameter(
                    description = "Unique identifier of the room to update",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id,
            @RequestBody @Valid RoomAvailabilityAlterationRequest request
    ) {
        return ResponseEntity.ok(service.alterAvailability(id, request));
    }
}
