package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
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
}
