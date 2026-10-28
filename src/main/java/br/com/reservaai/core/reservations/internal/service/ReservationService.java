package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.reservations.ReservationCreatedEvent;
import br.com.reservaai.core.reservations.enums.Status;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.mapper.ReservationMapper;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomApi;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository repository;
    private final ReservationMapper mapper;
    private final RoomApi roomApi;
    private final UserApi userApi;
    private final ApplicationEventPublisher events;

    @Transactional
    public ReservationResponse create(UUID requesterId, ReservationRequest request) {
        validate(request);

        Reservation saved = repository.save(mapper.toEntity(requesterId, request));
        return mapper.toResponse(saved);
    }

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

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
