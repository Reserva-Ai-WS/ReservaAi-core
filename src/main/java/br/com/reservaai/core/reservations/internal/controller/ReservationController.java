package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.reservations.internal.dto.AvailableDevicesResponse;
import br.com.reservaai.core.reservations.internal.dto.AvailableRoomResponse;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * REST controller responsible for managing reservation endpoints.
 *
 * <p>Provides operations to create room and device reservations
 * on behalf of the authenticated user.</p>
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reserves")
@Tag(name = "Reservations", description = "Endpoints for managing room and device reservations")
public class ReservationController {

    private final ReservationService service;


    /**
     * Creates a new reservation for the authenticated user.
     *
     * @param request        the payload containing the reservation details
     * @param authentication the authentication of the user making the request
     * @return the created reservation
     */
    @Operation(
            summary = "Create a reservation",
            description = "Creates a new room or device reservation with PENDING status."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Reservation successfully created"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "422", description = "Reservation data violates business rules")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Reservation information required for creation",
                    required = true
            )
            @RequestBody @Valid ReservationRequest request, Authentication authentication
    ) {
        String username = authentication.getName();
        return service.create(request, username);
    }

    /**
     * Lists the rooms free for the whole period.
     *
     * @param startAt the start date and time of the period.
     * @param endAt the end date and time of the period.
     * @return the list of rooms available in the period.
     */
    @Operation(
            summary = "List available rooms",
            description = "Returns the rooms with no PENDING/APPROVED reservation overlapping the period."
    )
    @ApiResponse(responseCode = "200", description = "Rooms free for the period")
    @ApiResponse(responseCode = "422", description = "Invalid period")
    @GetMapping("/rooms/available")
    public List<AvailableRoomResponse> availableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startAt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endAt
    ) {
        return service.availableRooms(startAt, endAt);
    }

    /**
     * Counts the units of a device category free for the period. Without a period,
     * returns the general stock (nothing is considered reserved).
     *
     * @param deviceCategory the category of the device.
     * @param startAt the start date and time of the period.
     * @param endAt the end date and time of the period.
     * @return the number of devices available in the period.
     */
    @Operation(
            summary = "Count available devices",
            description = "Returns how many units of the category are free for the period."
    )
    @ApiResponse(responseCode = "200", description = "Units free for the period")
    @ApiResponse(responseCode = "422", description = "Invalid category or period")
    @GetMapping("/devices/available")
    public AvailableDevicesResponse availableDevices(
            @RequestParam String deviceCategory,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startAt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endAt
    ) {
        return service.availableDevices(deviceCategory, startAt, endAt);
    }


    /**
     * Retrieves all room reservations for the current month.
     *
     * @return a list of reservations scheduled for the current month
     */
    @Operation(
            summary = "View monthly room reservations",
            description = "Retrieves all room reservations scheduled for the current month."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Monthly room reservations successfully retrieved"
            ),
            @ApiResponse(
                    responseCode = "204",
                    description = "No room reservations found for the current month"
            )
    })
    @GetMapping("/rooms")
    public List<ReservationResponse> viewMonthlyRoomReservations()
    {
        return service.viewMonthlyRoomReservations();
    }

    @GetMapping("/my-reservations")
    public List<ReservationResponse> myReservations(Authentication authentication) {
        String username = authentication.getName();
        return service.myReservations(username);
    }

    /**
     * Cancels the room reservation of the authenticated user.
     *
     * @param id             the unique identifier of the room reservation to cancel
     * @param authentication the authentication of the user making the request
     * @return the cancelled reservation with HTTP status 200
     */
    @Operation(
            summary = "Cancel a room reservation",
            description = "Cancels the room reservation identified by {id} when it belongs to the "
                    + "authenticated user. The reservation becomes CANCELED and the room period is "
                    + "released for new reservations."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reservation cancelled and room period released"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "The reservation belongs to another user"),
            @ApiResponse(responseCode = "404", description = "Reservation not found"),
            @ApiResponse(responseCode = "409", description = "The reservation can no longer be cancelled")
    })
    @DeleteMapping("/rooms/{id}")
    public ResponseEntity<ReservationResponse> cancelReservations(
            @Parameter(
                    description = "Unique identifier of the room reservation to be cancelled",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.cancelReservations(id, username));
    }

    /**
     * Cancels the device reservation of the authenticated user.
     *
     * @param id             the unique identifier of the device reservation to cancel
     * @param authentication the authentication of the user making the request
     * @return the cancelled reservation with HTTP status 200
     */
    @Operation(
            summary = "Cancel a device reservation",
            description = "Cancels the device reservation identified by {id} when it belongs to the "
                    + "authenticated user. The reservation becomes CANCELED and the reserved quantity "
                    + "of the device category is released back to the available stock."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reservation cancelled and quantity released to the stock"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "The reservation belongs to another user"),
            @ApiResponse(responseCode = "404", description = "Reservation not found or not a device reservation"),
            @ApiResponse(responseCode = "409", description = "The reservation can no longer be cancelled")
    })
    @DeleteMapping("/devices/{id}")
    public ResponseEntity<ReservationResponse> cancelDeviceReservations(
            @Parameter(
                    description = "Unique identifier of the device reservation to be cancelled",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.cancelDeviceReservations(id, username));
    }
}
