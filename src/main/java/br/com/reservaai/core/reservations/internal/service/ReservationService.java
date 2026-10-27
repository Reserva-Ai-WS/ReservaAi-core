package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.reservations.internal.mapper.ReservationMapper;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomApi;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository repository;
    private final ReservationMapper mapper;
    private final RoomApi roomApi;
    private final UserApi userApi;
    private final ApplicationEventPublisher events;

//    @Transactional
//    public ReservationResponse create(ReservationRequest request) {
//        Reservation saved = repository.save();
//        events.publishEvent(new ReservationCreatedEvent(saved.getId(), saved.getRequesterId()));
//        return mapper.toResponse(saved);
//    }
}
