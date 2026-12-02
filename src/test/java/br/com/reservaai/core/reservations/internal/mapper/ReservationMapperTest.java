package br.com.reservaai.core.reservations.internal.mapper;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.dto.ReservationDecisionRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationRequest;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests of {@link ReservationMapper}. The mapper has no dependencies,
 * so it is instantiated directly.
 */
class ReservationMapperTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ReservationMapper mapper = new ReservationMapper();

    private final ZonedDateTime startAt = ZonedDateTime.of(2026, 11, 16, 12, 0, 0, 0, ZoneOffset.UTC);
    private final ZonedDateTime endAt = startAt.plusHours(2);

    @Test
    @DisplayName("Should map a room request to an entity pending SENAI approval with quantity 1")
    void shouldMapRoomRequestToEntity() {

        UUID requesterId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        ReservationRequest request = new ReservationRequest(roomId, null, null, startAt, endAt, "Aula de robótica");

        Reservation entity = mapper.toEntity(requesterId, request);

        assertEquals(requesterId, entity.getRequesterId());
        assertEquals(ReservationStatus.PENDING_SENAI, entity.getStatus());
        assertEquals(roomId, entity.getRoomId());
        assertNull(entity.getDeviceCategory());
        assertEquals(1, entity.getQuantity());
        assertEquals(startAt, entity.getStartAt());
        assertEquals(endAt, entity.getEndAt());
        assertEquals("Aula de robótica", entity.getPurpose());
    }

    @Test
    @DisplayName("Should map a device request to an entity with trimmed category and requested quantity")
    void shouldMapDeviceRequestToEntity() {

        UUID requesterId = UUID.randomUUID();
        ReservationRequest request = new ReservationRequest(null, " TABLET ", 4, startAt, endAt, "Aula prática");

        Reservation entity = mapper.toEntity(requesterId, request);

        assertEquals(ReservationStatus.PENDING_SENAI, entity.getStatus());
        assertNull(entity.getRoomId());
        assertEquals("TABLET", entity.getDeviceCategory());
        assertEquals(4, entity.getQuantity());
    }

    @Test
    @DisplayName("Should map an entity to a response in the America/Sao_Paulo zone")
    void shouldMapEntityToResponseInTheSystemZone() {

        UUID id = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        Reservation entity = Reservation.builder()
                .id(id)
                .requesterId(requesterId)
                .status(ReservationStatus.APPROVED)
                .roomId(roomId)
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Reunião")
                .createdAt(startAt.minusDays(3))
                .build();

        ReservationResponse response = mapper.toResponse(entity, "Sala de Reunião");

        assertEquals(id, response.id());
        assertEquals(requesterId, response.requesterId());
        assertEquals(ReservationStatus.APPROVED, response.status());
        assertEquals(roomId, response.roomId());
        assertEquals("Sala de Reunião", response.roomName());
        assertEquals(1, response.quantity());
        assertEquals("Reunião", response.purpose());
        assertEquals(ZONE, response.startAt().getZone());
        assertEquals(startAt.toInstant(), response.startAt().toInstant());
        assertEquals(9, response.startAt().getHour(), "12:00 UTC is 09:00 in Sao Paulo");
        assertEquals(ZONE, response.endAt().getZone());
        assertNull(response.rejectionReason());
    }

    @Test
    @DisplayName("Should keep the creation date null when the entity was not persisted yet")
    void shouldKeepCreationDateNullWhenNotPersisted() {

        Reservation entity = Reservation.builder()
                .status(ReservationStatus.PENDING_SENAI)
                .deviceCategory("TABLET")
                .quantity(2)
                .startAt(startAt)
                .endAt(endAt)
                .build();

        ReservationResponse response = mapper.toResponse(entity, "");

        assertNull(response.createdAt());
        assertEquals("TABLET", response.deviceCategory());
    }

    @Test
    @DisplayName("Should map a list using the room name for room reservations and null for devices")
    void shouldMapListWithRoomNames() {

        UUID roomId = UUID.randomUUID();
        Reservation roomReservation = Reservation.builder()
                .id(UUID.randomUUID()).roomId(roomId).status(ReservationStatus.APPROVED)
                .quantity(1).startAt(startAt).endAt(endAt).build();
        Reservation deviceReservation = Reservation.builder()
                .id(UUID.randomUUID()).deviceCategory("NOTEBOOK").status(ReservationStatus.APPROVED)
                .quantity(2).startAt(startAt).endAt(endAt).build();

        List<ReservationResponse> responses = mapper.toResponseList(
                List.of(roomReservation, deviceReservation),
                Map.of(roomId, "Sala de Conectividade")
        );

        assertEquals(2, responses.size());
        assertEquals("Sala de Conectividade", responses.get(0).roomName());
        assertNull(responses.get(1).roomName());
        assertEquals("NOTEBOOK", responses.get(1).deviceCategory());
    }

    @Test
    @DisplayName("Should use the room name snapshot when the room is not in the map anymore")
    void shouldUseRoomNameSnapshotWhenRoomIsNotInTheMap() {

        UUID roomId = UUID.randomUUID();
        Reservation reservation = Reservation.builder()
                .id(UUID.randomUUID()).roomId(roomId).roomName("Sala Removida")
                .status(ReservationStatus.APPROVED).quantity(1).startAt(startAt).endAt(endAt).build();

        List<ReservationResponse> responses = mapper.toResponseList(List.of(reservation), Map.of());

        assertEquals("Sala Removida", responses.get(0).roomName());
    }

    @Test
    @DisplayName("Should populate rejectionReason for rejected reservations when provided")
    void shouldMapListWithRejectionReasons() {

        UUID roomId = UUID.randomUUID();
        Reservation rejected = Reservation.builder()
                .id(UUID.randomUUID()).roomId(roomId).status(ReservationStatus.REJECTED)
                .quantity(1).startAt(startAt).endAt(endAt).build();
        Reservation approved = Reservation.builder()
                .id(UUID.randomUUID()).roomId(roomId).status(ReservationStatus.APPROVED)
                .quantity(1).startAt(startAt).endAt(endAt).build();

        List<ReservationResponse> responses = mapper.toResponseList(
                List.of(rejected, approved),
                Map.of(roomId, "Sala A"),
                Map.of(),
                Map.of(rejected.getId(), "Conflito com evento interno")
        );

        assertEquals(2, responses.size());
        assertEquals("Conflito com evento interno", responses.get(0).rejectionReason());
        assertNull(responses.get(1).rejectionReason());
    }

    @Test
    @DisplayName("Should map a decision request to a decision entity")
    void shouldMapDecisionRequestToEntity() {

        UUID decidedBy = UUID.randomUUID();
        Reservation reservation = Reservation.builder().id(UUID.randomUUID()).build();
        ReservationDecisionRequest request = new ReservationDecisionRequest(
                ApprovalStage.WEG, Decision.APPROVED, null);

        ReservationDecision decision = mapper.toDecisionEntity(request, decidedBy, reservation);

        assertSame(reservation, decision.getReservation());
        assertEquals(ApprovalStage.WEG, decision.getStage());
        assertEquals(Decision.APPROVED, decision.getDecision());
        assertEquals(decidedBy, decision.getDecidedBy());
        assertNotNull(decision.getDecidedAt());
    }

    @Test
    @DisplayName("Should record the given stage instead of the one sent in the request")
    void shouldUseGivenStageInsteadOfRequestStage() {
        UUID decidedBy = UUID.randomUUID();
        Reservation reservation = Reservation.builder().id(UUID.randomUUID()).build();
        ReservationDecisionRequest request = new ReservationDecisionRequest(
                ApprovalStage.WEG, Decision.REJECTED, "Sala em manutenção");

        ReservationDecision decision = mapper.toDecisionEntity(
                request, ApprovalStage.MANAGEMENT, decidedBy, reservation);

        assertEquals(ApprovalStage.MANAGEMENT, decision.getStage());
        assertEquals(Decision.REJECTED, decision.getDecision());
        assertEquals("Sala em manutenção", decision.getRejectionReason());
        assertEquals(decidedBy, decision.getDecidedBy());
        assertSame(reservation, decision.getReservation());
    }
}
