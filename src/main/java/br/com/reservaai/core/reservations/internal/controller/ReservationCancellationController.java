package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller that exposes the room reservation cancellation endpoint (US-15).
 *
 * <p>Only the authenticated owner is allowed to cancel a reservation, so the user
 * is read from the {@link Authentication} filled by the JWT filter.</p>
 *
 * @since v1.0
 * @author gabriel_behling
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservations", description = "Endpoints for managing room and device reservations")
public class ReservationCancellationController {

    private final ReservationService service;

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
    @DeleteMapping("/salas/{id}")
    public ResponseEntity<ReservationResponse> cancelarReservaSala(
            @Parameter(
                    description = "Unique identifier of the room reservation to be cancelled",
                    example = "550e8400-e29b-41d4-a716-446655440000",
                    required = true
            )
            @PathVariable UUID id,
            Authentication authentication
    ) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.cancelarReservaSala(id, username));
    }
}
