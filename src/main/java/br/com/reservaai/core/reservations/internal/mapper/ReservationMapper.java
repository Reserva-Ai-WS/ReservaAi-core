package br.com.reservaai.core.reservations.internal.mapper;

import br.com.reservaai.core.reservations.enums.Status;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Mapper component responsible for converting between {@link Reservation} entities
 * and their corresponding Data Transfer Objects ({@link ReservationRequest}, {@link ReservationResponse}).
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@Component
public class ReservationMapper {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private ZonedDateTime local(ZonedDateTime z) {
        return z == null ? null : z.withZoneSameInstant(ZONE);
    }

    /**
     * Converts a {@link ReservationRequest} DTO into a {@link Reservation} entity.
     *
     * @param request Payload containing reservation record data.
     * @return {@link Reservation} entity populated with request data.
     */
    public Reservation toEntity(UUID requesterId, ReservationRequest request){

        boolean room = request.roomId() != null;

        return Reservation.builder()
                .requesterId(requesterId)
                .status(Status.PENDING)
                .roomId(room ? request.roomId() : null)
                .deviceCategory(room ? null : request.deviceCategory().trim())
                .quantity(room ? 1 : request.quantity())
                .startAt(request.startAt())
                .endAt(request.endAt())
                .purpose(request.purpose())
                .build();
    }

    /**
     * Converts a {@link Reservation} entity into a {@link ReservationResponse} DTO.
     *
     * @param reservation The {@link Reservation} entity to convert.
     * @return {@link ReservationResponse} containing public reservation attributes.
     */
    public ReservationResponse toResponse(Reservation reservation){

        return new ReservationResponse(
                reservation.getId(),
                reservation.getRequesterId(),
                reservation.getStatus(),
                reservation.getRoomId(),
                reservation.getDeviceCategory(),
                reservation.getQuantity(),
                local(reservation.getStartAt()),
                local(reservation.getEndAt()),
                reservation.getPurpose(),
                local(reservation.getCreatedAt())
        );
    }

    /**
     * Converts a list of {@link Reservation} entities into a list of {@link ReservationResponse} DTOs.
     *
     * @param reservations List of {@link Reservation} entities.
     * @return List of mapped {@link ReservationResponse} DTOs, or an empty list if input is null.
     */
    public List<ReservationResponse> toResponseList(List<Reservation> reservations) {
        return reservations.stream()
                .map(this::toResponse)
                .toList();
    }
}
