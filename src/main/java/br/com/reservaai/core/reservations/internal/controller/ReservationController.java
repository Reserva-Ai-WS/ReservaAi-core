package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reserves")
public class ReservationController {

    private final ReservationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse create(@Valid @RequestBody ReservationRequest request, Principal principal) {
        return service.create(UUID.fromString("7296b133-773b-4ee3-b60d-756c76acb7c4"), request);
    }

    private UUID currentUser(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
