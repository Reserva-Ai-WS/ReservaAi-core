package br.com.reservaai.core.reservations.internal.mapper;

import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.dto.ReservationDecisionRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationDecisionResponse;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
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

    /**
     * Converts a date and time to the America/Sao_Paulo time zone.
     *
     * @param z the date and time to convert, may be {@code null}
     * @return the same instant in the America/Sao_Paulo zone, or {@code null} if {@code z} is {@code null}
     */
    private ZonedDateTime local(ZonedDateTime z) {
        return z == null ? null : z.withZoneSameInstant(ZONE);
    }

    /**
     * Converts a {@link ReservationRequest} DTO into a {@link Reservation} entity.
     *
     * @param requesterId the ID of the user who made the reservation.
     * @param request Payload containing reservation record data.
     * @return {@link Reservation} entity populated with request data.
     */
    public Reservation toEntity(UUID requesterId, ReservationRequest request){

        boolean room = request.roomId() != null;

        return Reservation.builder()
                .requesterId(requesterId)
                .status(ReservationStatus.PENDING_SENAI)
                .roomId(room ? request.roomId() : null)
                .deviceCategory(room ? null : request.deviceCategory().trim().toUpperCase())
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
     * @param roomName the name of the room
     * @return {@link ReservationResponse} containing public reservation attributes.
     */
    public ReservationResponse toResponse(Reservation reservation, String roomName){
        return toResponse(reservation, roomName, null, null, null);
    }

    /**
     * Converts a {@link Reservation} entity into a {@link ReservationResponse} DTO that also carries
     * the name and the role of the requester.
     *
     * @param reservation   The {@link Reservation} entity to convert.
     * @param roomName      the name of the room
     * @param requesterName the name of the user who made the reservation
     * @param requesterRole the role label of the user who made the reservation
     * @return {@link ReservationResponse} containing public reservation attributes.
     */
    public ReservationResponse toResponse(Reservation reservation, String roomName,
                                          String requesterName, String requesterRole){
        return toResponse(reservation, roomName, requesterName, requesterRole, null);
    }

    /**
     * Converts a {@link Reservation} entity into a {@link ReservationResponse} DTO that also carries
     * the requester metadata and the rejection reason when applicable.
     *
     * @param reservation     The {@link Reservation} entity to convert.
     * @param roomName        the name of the room
     * @param requesterName   the name of the user who made the reservation
     * @param requesterRole   the role label of the user who made the reservation
     * @param rejectionReason the justification provided when the reservation was rejected, or {@code null}
     * @return {@link ReservationResponse} containing public reservation attributes.
     */
    public ReservationResponse toResponse(Reservation reservation, String roomName,
                                          String requesterName, String requesterRole,
                                          String rejectionReason){

        return new ReservationResponse(
                reservation.getId(),
                reservation.getRequesterId(),
                reservation.getStatus(),
                reservation.getRoomId(),
                roomName,
                reservation.getDeviceCategory(),
                reservation.getQuantity(),
                local(reservation.getStartAt()),
                local(reservation.getEndAt()),
                reservation.getPurpose(),
                local(reservation.getCreatedAt()),
                requesterName,
                requesterRole,
                rejectionReason
        );
    }

    /**
     * Converts a list of {@link Reservation} entities into {@link ReservationResponse} DTOs, filling
     * the room name and the requester data.
     *
     * @param reservations List of {@link Reservation} entities.
     * @param roomNames    Room names by room id; may be empty.
     * @param requesters   Requesters by user id; may be empty.
     * @return List of mapped {@link ReservationResponse} DTOs.
     */
    public List<ReservationResponse> toResponseList(List<Reservation> reservations, Map<UUID, String> roomNames,
                                                    Map<UUID, UserSummary> requesters) {
        return toResponseList(reservations, roomNames, requesters, Map.of());
    }

    /**
     * Converts a list of {@link Reservation} entities into {@link ReservationResponse} DTOs, filling
     * the room name, requester data, and rejection reasons.
     *
     * @param reservations     List of {@link Reservation} entities.
     * @param roomNames        Room names by room id; may be empty.
     * @param requesters       Requesters by user id; may be empty.
     * @param rejectionReasons Rejection reasons by reservation id; may be empty.
     * @return List of mapped {@link ReservationResponse} DTOs.
     */
    public List<ReservationResponse> toResponseList(List<Reservation> reservations, Map<UUID, String> roomNames,
                                                    Map<UUID, UserSummary> requesters,
                                                    Map<UUID, String> rejectionReasons) {
        return reservations.stream()
                .map(r -> mapOne(r, roomNames, requesters, rejectionReasons))
                .toList();
    }

    /**
     * Converts a page of {@link Reservation} entities into a page of {@link ReservationResponse} DTOs,
     * keeping the pagination metadata.
     *
     * @param reservations     Page of {@link Reservation} entities.
     * @param roomNames        Room names by room id; may be empty.
     * @param requesters       Requesters by user id; may be empty.
     * @param rejectionReasons Rejection reasons by reservation id; may be empty.
     * @return Page of mapped {@link ReservationResponse} DTOs.
     */
    public Page<ReservationResponse> toResponsePage(Page<Reservation> reservations, Map<UUID, String> roomNames,
                                                    Map<UUID, UserSummary> requesters,
                                                    Map<UUID, String> rejectionReasons) {
        return reservations.map(r -> mapOne(r, roomNames, requesters, rejectionReasons));
    }

    private ReservationResponse mapOne(Reservation reservation, Map<UUID, String> roomNames,
                                       Map<UUID, UserSummary> requesters, Map<UUID, String> rejectionReasons) {
        UserSummary requester = reservation.getRequesterId() == null ? null : requesters.get(reservation.getRequesterId());
        String rejectionReason = reservation.getId() == null ? null : rejectionReasons.get(reservation.getId());
        String roomName = reservation.getRoomId() == null ? null
                : roomNames.getOrDefault(reservation.getRoomId(),
                        reservation.getRoomName() != null ? reservation.getRoomName() : "Sala não encontrada");
        return toResponse(
                reservation,
                roomName,
                requester == null ? null : requester.name(),
                requester == null ? null : requester.roleName(),
                rejectionReason);
    }

    /**
     * Converts a list of {@link Reservation} entities into {@link ReservationResponse} DTOs,
     * filling the room name from the given map (room id -> name).
     *
     * @param reservations List of {@link Reservation} entities.
     * @param roomNames    Room names by room id; may be empty.
     * @return List of mapped {@link ReservationResponse} DTOs.
     */
    public List<ReservationResponse> toResponseList(List<Reservation> reservations, Map<UUID, String> roomNames) {
        return toResponseList(reservations, roomNames, Map.of(), Map.of());
    }

    /**
     * Converts a decision request into a {@link ReservationDecision} entity,
     * using the stage informed in the request.
     *
     * @param request     the decision sent by the approver
     * @param decidedBy   id of the user who made the decision
     * @param reservation the reservation being decided
     * @return the decision entity, not yet persisted
     */
    public ReservationDecision toDecisionEntity(
            ReservationDecisionRequest request,
            UUID decidedBy,
            Reservation reservation
    ) {
        return toDecisionEntity(request, request.stage(), decidedBy, reservation);
    }

    /**
     * Converts a decision request into a {@link ReservationDecision} entity,
     * recording the given stage instead of the one sent by the client.
     * The service calls this method with the stage worked out from the reservation status,
     * so a client cannot record a decision under another stage.
     *
     * @param request     the decision sent by the approver (decision and rejection reason)
     * @param stage       the approval stage the reservation is actually in
     * @param decidedBy   id of the user who made the decision
     * @param reservation the reservation being decided
     * @return the decision entity, not yet persisted
     */
    public ReservationDecision toDecisionEntity(
            ReservationDecisionRequest request,
            ApprovalStage stage,
            UUID decidedBy,
            Reservation reservation
    ) {
        return ReservationDecision.builder()
                .stage(stage)
                .decision(request.decision())
                .decidedBy(decidedBy)
                .reservation(reservation)
                .decidedAt(ZonedDateTime.now())
                .rejectionReason(request.rejectionReason())
                .build();
    }

    public ReservationDecisionResponse toDecisionResponse(
            ReservationDecision entity
    ) {
        return new ReservationDecisionResponse(
                entity.getId(),
                entity.getReservation().getId(),
                entity.getStage(),
                entity.getDecision(),
                entity.getDecidedBy(),
                entity.getDecidedAt(),
                entity.getRejectionReason()
        );
    }
}
