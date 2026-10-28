package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.mapper.ReservationMapper;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomApi;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

/**
 * Service responsible for the business rules of reservations.
 * <p>
 * Validates reservation requests, resolves the requesting user,
 * and persists new reservations of rooms or devices.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository repository;
    private final ReservationMapper mapper;
    private final RoomApi roomApi;
    private final UserApi userApi;
    private final ApplicationEventPublisher events;

    /**
     * Creates a new reservation with PENDING status for the requesting user after validating the request.
     *
     * @param request  Payload containing the reservation details.
     * @param username Email or registration of the authenticated user making the request.
     * @return {@link ReservationResponse} containing details of the saved reservation.
     * @throws UsernameNotFoundException if no user is found for the given username.
     * @throws ResponseStatusException   if the request violates the reservation rules (HTTP 422).
     */
    @Transactional
    public ReservationResponse create(ReservationRequest request, String username) {

        UserSummary user = userApi.findByEmailOrRegistration(username).orElseThrow(() -> new UsernameNotFoundException("Não foi possivém buscar pelo usuário!"));
        validate(request);

        Reservation saved = repository.save(mapper.toEntity(user.id(), request));
        return mapper.toResponse(saved);
    }

    /**
     * Validates the business rules of a reservation request.
     * <p>
     * The request must target either a room or a device category (never both),
     * device reservations need a quantity of at least 1, and the period must
     * start in the future and end after it starts.
     * </p>
     *
     * @param request Payload containing the reservation details to validate.
     * @throws ResponseStatusException if any rule is violated (HTTP 422).
     */
    private void validate(ReservationRequest request) {
        boolean room = request.roomId() != null;
        boolean device = request.deviceCategory() != null && !request.deviceCategory().isBlank();

        if (room == device) {
            throw bad("Inform roomId (room) OR deviceCategory + quantity (device), never both");
        }
        if (device && (request.quantity() == null || request.quantity() < 1)) {
            throw bad("quantity must be at least 1 for device reservations");
        }
        if (!request.endAt().isAfter(request.startAt())) {
            throw bad("endAt must be after startAt");
        }
        if (!request.startAt().isAfter(Instant.now())) {
            throw bad("startAt must be in the future");
        }
    }

    /**
     * Builds an HTTP 422 exception for an invalid reservation request.
     *
     * @param message Description of the violated rule.
     * @return {@link ResponseStatusException} with status 422 and the given message.
     */
    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
