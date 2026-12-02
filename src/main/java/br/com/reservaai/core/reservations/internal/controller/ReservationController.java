package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.reservations.internal.dto.*;
import br.com.reservaai.core.reservations.internal.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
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
            @ApiResponse(responseCode = "404", description = "Room not found"),
            @ApiResponse(responseCode = "409", description = "Room or device quantity is not available for the period"),
            @ApiResponse(responseCode = "422", description = "Reservation data violates business rules (weekend, hours outside 07:30-21:45, "
                    + "different start and end days, past date, invalid category or quantity)")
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
    public ResponseEntity<List<AvailableRoomResponse>> availableRooms(
            @Parameter(
                    description = "Start date and time of the period",
                    example = "2026-11-05T08:00:00-03:00",
                    required = true
            )
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startAt,
            @Parameter(
                    description = "End date and time of the period",
                    example = "2026-11-05T10:00:00-03:00",
                    required = true
            )
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endAt
    ) {
        return ResponseEntity.ok(service.availableRooms(startAt, endAt));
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
    public ResponseEntity<AvailableDevicesResponse> availableDevices(
            @Parameter(
                    description = "Category of the device",
                    example = "HEADPHONE",
                    required = true
            )
            @RequestParam String deviceCategory,
            @Parameter(
                    description = "Start date and time of the period; without a period the general stock is returned",
                    example = "2026-11-05T08:00:00-03:00"
            )
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startAt,
            @Parameter(
                    description = "End date and time of the period; without a period the general stock is returned",
                    example = "2026-11-05T10:00:00-03:00"
            )
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endAt
    ) {
        return ResponseEntity.ok(service.availableDevices(deviceCategory, startAt, endAt));
    }

    /**
     * Retrieves the approved reservations (rooms and devices) scheduled from the current month onward.
     *
     * @param pageable the pagination information
     * @return a page of approved reservations
     */
    @Operation(
            summary = "View monthly reservations",
            description = "Retrieves the approved reservations (rooms and devices) scheduled from the current month onward, page by page."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Monthly reservations successfully retrieved"
            )
    })
    @GetMapping("/monthly")
    public ResponseEntity<Page<ReservationResponse>> viewMonthlyReservations(
            @PageableDefault(size = 20, sort = "startAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(service.viewMonthlyReservations(pageable));
    }

    /**
     * Returns the reservations of the logged-in user, page by page.
     *
     * @param authentication the data of the logged-in user
     * @param pageable       the pagination information
     * @return a page of the user's reservations with HTTP status 200 (OK)
     */
    @Operation(
            summary = "List my reservations",
            description = "Returns the reservations of the logged-in user, from the newest to the oldest, page by page."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reservations found"
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User is not authenticated"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "User not found"
            )
    })
    @GetMapping("/my-reservations")
    public ResponseEntity<Page<ReservationResponse>> myReservations(
            Authentication authentication,
            @PageableDefault(size = 20, sort = "startAt", direction = Sort.Direction.DESC) Pageable pageable) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.myReservations(username, pageable));
    }

    /**
     * Returns the reservations that are waiting for approval.
     *
     * @param authentication
    the data of the logged-in user
     * @return
    the list of pending reservations with HTTP status 200 (OK)
     */
    @Operation(
            summary = "List pending reservations",
            description =
                    "Returns the pending room reservations the user can review. MANAGEMENT sees only reservations made by SENAI users; WEG sees all of them."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reservations found",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ReservationResponse.class))
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User is not authenticated",
                    content =
                    @Content
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User does not have permission",
                    content =
                    @Content
            )
    })
    @GetMapping("/pending")
    public ResponseEntity<List<ReservationResponse>> searchPendingReservations(Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.searchPendingReservations(username));
    }


    /**
     * Returns the reservations that were approved.
     *
     * @param authentication
    the data of the logged-in user
     * @return
    the list of approved reservations with HTTP status 200 (OK)
     */
    @Operation(
            summary = "List approved reservations",
            description =
                    "Returns all approved room reservations. Only WEG users can access it."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Reservations found",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ReservationResponse.class))
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "User is not authenticated",
                    content =
                    @Content
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "User does not have permission",
                    content =
                    @Content
            )
    })
    @GetMapping("/approved")
    public ResponseEntity<List<ReservationResponse>> searchApprovedReservations() {
        return ResponseEntity.ok(service.searchApprovedReservations());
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
                    + "authenticated user. The reservation becomes CANCELLED and the room period is "
                    + "released for new reservations."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reservation cancelled and room period released"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "The reservation belongs to another user (only WEG may cancel approved reservations of others)"),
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
     * Administratively cancels an approved room reservation.
     *
     * @param id the unique identifier of the approved room reservation to cancel
     * @return the cancelled reservation with HTTP status 200
     */
    @Operation(
            summary = "Cancel an approved room reservation",
            description = "Administratively cancels the approved room reservation identified by {id}. "
                    + "Restricted to WEG staff, who may cancel the reservation even when it was created "
                    + "by another user. The reservation becomes CANCELLED and the room period is "
                    + "released for new reservations."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reservation cancelled and room period released"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "The user does not have the WEG role"),
            @ApiResponse(responseCode = "404", description = "Reservation not found or not a room reservation"),
            @ApiResponse(responseCode = "409", description = "The reservation is not APPROVED")
    })
    @DeleteMapping("/rooms/{id}/approved")
    public ResponseEntity<ReservationResponse> cancelApprovedRoomReservation(
            @Parameter(
                    description = "Unique identifier of the approved room reservation to be cancelled",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(service.cancelApprovedRoomReservation(id));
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
                    + "authenticated user. The reservation becomes CANCELLED and the reserved quantity "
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

    /**
     * Approves or rejects a room reservation based on the current approval stage.
     *
     * @param authentication the authentication of the user making the decision
     * @param id             the unique identifier of the room reservation to decide
     * @param request        the payload containing the approval stage and decision
     * @return the recorded reservation decision with HTTP status 200
     */
    @Operation(
            summary = "Approve or reject a room reservation",
            description = "Processes an approval or rejection decision for the room reservation identified by {id}. "
                    + "Only users authorized for the current approval stage (SENAI or WEG) can make a decision. "
                    + "An approval by SENAI forwards the reservation to WEG for a second decision, "
                    + "while an approval by WEG finalizes the reservation. A rejection immediately marks "
                    + "the reservation as REJECTED."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reservation decision successfully recorded"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload or missing rejection reason"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "User is not authorized to decide at the current approval stage"),
            @ApiResponse(responseCode = "404", description = "Reservation not found"),
            @ApiResponse(responseCode = "409", description = "Reservation is not awaiting a decision, or the SENAI approval is missing")
    })
    @PatchMapping("/rooms/{id}/approval")
    public ResponseEntity<ReservationDecisionResponse> approveRoomReservationWeg(
            Authentication authentication,
            @Parameter(
                    description = "Unique identifier of the room reservation to be decided",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id,
            @Valid @RequestBody ReservationDecisionRequest request
    ) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.approveRoomReservation(request, username, id));
    }
}
