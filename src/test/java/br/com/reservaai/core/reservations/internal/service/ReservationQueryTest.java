package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.devices.DeviceApi;
import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.reservations.enums.Decision;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.dto.AvailableDevicesResponse;
import br.com.reservaai.core.reservations.internal.dto.AvailableRoomResponse;
import br.com.reservaai.core.reservations.internal.dto.ReservationResponse;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import br.com.reservaai.core.reservations.internal.mapper.ReservationMapper;
import br.com.reservaai.core.reservations.internal.repository.ReservationDecisionRepository;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomApi;
import br.com.reservaai.core.room.RoomSummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the query methods of {@link ReservationService}: available rooms,
 * available devices, monthly calendar, "my reservations" and pending reservations.
 * <p>
 * The repositories, the mapper and the APIs of the other modules are mocked,
 * so only the business logic of the service is exercised.
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class ReservationQueryTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Pageable PAGE = PageRequest.of(0, 20);

    @Mock
    private ReservationRepository repository;

    @Mock
    private ReservationDecisionRepository decisionRepository;

    @Mock
    private ReservationMapper mapper;

    @Mock
    private DeviceApi deviceApi;

    @Mock
    private RoomApi roomApi;

    @Mock
    private UserApi userApi;

    @Mock
    private ApplicationEventPublisher events;

    @InjectMocks
    private ReservationService service;

    private final ZonedDateTime startAt = ZonedDateTime.now(ZONE).plusDays(5).withHour(9).withMinute(0).withSecond(0).withNano(0);
    private final ZonedDateTime endAt = startAt.plusHours(2);

    // ------------------------------------------------------------------
    // availableRooms
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should return only the rooms that are not busy in the period")
    void shouldReturnOnlyFreeRooms() {

        UUID freeA = UUID.randomUUID();
        UUID busy = UUID.randomUUID();
        UUID freeB = UUID.randomUUID();

        when(roomApi.findAll()).thenReturn(List.of(
                new RoomSummary(freeA, 20, "Sala A"),
                new RoomSummary(busy, 10, "Sala B"),
                new RoomSummary(freeB, 30, "Sala C")
        ));
        when(repository.findBusyRoomIds(ReservationStatus.BLOCKING, startAt, endAt)).thenReturn(List.of(busy));

        List<AvailableRoomResponse> result = service.availableRooms(startAt, endAt);

        assertEquals(List.of(
                new AvailableRoomResponse(freeA, "Sala A"),
                new AvailableRoomResponse(freeB, "Sala C")
        ), result);
    }

    @Test
    @DisplayName("Should return an empty list when every room is busy")
    void shouldReturnEmptyListWhenEveryRoomIsBusy() {

        UUID roomId = UUID.randomUUID();

        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala A")));
        when(repository.findBusyRoomIds(ReservationStatus.BLOCKING, startAt, endAt)).thenReturn(List.of(roomId));

        assertTrue(service.availableRooms(startAt, endAt).isEmpty());
    }

    @Test
    @DisplayName("Should answer 422 when the end of the room period is not after the start")
    void shouldRejectRoomPeriodWithEndBeforeStart() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.availableRooms(endAt, startAt)
        );

        assertEquals(422, exception.getStatusCode().value());
        assertEquals("O término deve ser depois do início.", exception.getReason());

        verifyNoInteractions(repository, roomApi);
    }

    @Test
    @DisplayName("Should answer 422 when the room period is missing")
    void shouldRejectRoomPeriodWhenItIsMissing() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.availableRooms(null, endAt)
        );

        assertEquals(422, exception.getStatusCode().value());

        verifyNoInteractions(repository, roomApi);
    }

    // ------------------------------------------------------------------
    // availableDevices
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 422 when the device category is blank")
    void shouldRejectBlankDeviceCategory() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.availableDevices("  ", startAt, endAt)
        );

        assertEquals(422, exception.getStatusCode().value());
        assertEquals("Informe a categoria do dispositivo.", exception.getReason());

        verifyNoInteractions(deviceApi, repository);
    }

    @Test
    @DisplayName("Should answer 422 when the device category is null")
    void shouldRejectNullDeviceCategory() {

        assertThrows(ResponseStatusException.class, () -> service.availableDevices(null, startAt, endAt));

        verifyNoInteractions(deviceApi, repository);
    }

    @Test
    @DisplayName("Should return the whole stock when no period is informed")
    void shouldReturnWholeStockWhenNoPeriodIsInformed() {

        when(deviceApi.countByDeviceCategories("TABLET")).thenReturn(5L);

        AvailableDevicesResponse result = service.availableDevices(" TABLET ", null, null);

        assertEquals(5, result.available());

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Should subtract the reserved units from the stock in the period")
    void shouldSubtractReservedUnitsFromTheStock() {

        when(deviceApi.countByDeviceCategories("TABLET")).thenReturn(5L);
        when(repository.sumReservedQuantity("TABLET", ReservationStatus.BLOCKING, startAt, endAt)).thenReturn(2L);

        AvailableDevicesResponse result = service.availableDevices("TABLET", startAt, endAt);

        assertEquals(3, result.available());
    }

    @Test
    @DisplayName("Should normalize a lowercase device category before querying the stock and the reservations")
    void shouldNormalizeLowercaseDeviceCategory() {

        when(deviceApi.countByDeviceCategories("TABLET")).thenReturn(5L);
        when(repository.sumReservedQuantity("TABLET", ReservationStatus.BLOCKING, startAt, endAt)).thenReturn(2L);

        AvailableDevicesResponse result = service.availableDevices("tablet", startAt, endAt);

        assertEquals(3, result.available());
        verify(deviceApi).countByDeviceCategories("TABLET");
        verify(repository).sumReservedQuantity("TABLET", ReservationStatus.BLOCKING, startAt, endAt);
    }

    @Test
    @DisplayName("Should never return a negative quantity of available devices")
    void shouldNeverReturnNegativeQuantity() {

        when(deviceApi.countByDeviceCategories("NOTEBOOK")).thenReturn(2L);
        when(repository.sumReservedQuantity("NOTEBOOK", ReservationStatus.BLOCKING, startAt, endAt)).thenReturn(7L);

        AvailableDevicesResponse result = service.availableDevices("NOTEBOOK", startAt, endAt);

        assertEquals(0, result.available());
    }

    @Test
    @DisplayName("Should answer 422 when the device period is invalid")
    void shouldRejectDevicePeriodWithEndBeforeStart() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.availableDevices("TABLET", endAt, startAt)
        );

        assertEquals(422, exception.getStatusCode().value());

        verifyNoInteractions(deviceApi, repository);
    }

    // ------------------------------------------------------------------
    // viewMonthlyReservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should return the approved reservations of the next 12 months with the room names")
    void shouldReturnMonthlyReservations() {

        UUID roomId = UUID.randomUUID();
        Reservation roomReservation = Reservation.builder()
                .id(UUID.randomUUID()).roomId(roomId).status(ReservationStatus.APPROVED).quantity(1).build();
        Reservation deviceReservation = Reservation.builder()
                .id(UUID.randomUUID()).deviceCategory("TABLET").status(ReservationStatus.APPROVED).quantity(2).build();
        ReservationResponse roomResponse = mock(ReservationResponse.class);
        ReservationResponse deviceResponse = mock(ReservationResponse.class);

        when(repository.findReservationsByStatusBetween(
                eq(ReservationStatus.APPROVED), any(ZonedDateTime.class), any(ZonedDateTime.class), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(roomReservation, deviceReservation), PAGE, 2));
        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala de Conectividade")));
        when(mapper.toResponse(roomReservation, "Sala de Conectividade")).thenReturn(roomResponse);
        when(mapper.toResponse(deviceReservation, "")).thenReturn(deviceResponse);

        Page<ReservationResponse> result = service.viewMonthlyReservations(PAGE);

        assertEquals(List.of(roomResponse, deviceResponse), result.getContent());
        assertEquals(2, result.getTotalElements());
    }

    @Test
    @DisplayName("Should search from the first day of the current month until 12 months later")
    void shouldSearchFromTheFirstDayOfTheCurrentMonth() {

        ArgumentCaptor<ZonedDateTime> from = ArgumentCaptor.forClass(ZonedDateTime.class);
        ArgumentCaptor<ZonedDateTime> to = ArgumentCaptor.forClass(ZonedDateTime.class);

        when(repository.findReservationsByStatusBetween(
                eq(ReservationStatus.APPROVED), from.capture(), to.capture(), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(), PAGE, 0));
        when(roomApi.findAll()).thenReturn(List.of());

        assertTrue(service.viewMonthlyReservations(PAGE).isEmpty());

        assertEquals(1, from.getValue().getDayOfMonth());
        assertEquals(LocalTime.MIDNIGHT, from.getValue().toLocalTime());
        assertEquals(ZONE, from.getValue().getZone());
        assertEquals(ZonedDateTime.now(ZONE).getMonth(), from.getValue().getMonth());
        assertEquals(from.getValue().plusMonths(12), to.getValue());
    }

    @Test
    @DisplayName("Should use a fallback name when the room of the reservation no longer exists")
    void shouldUseFallbackNameWhenRoomNoLongerExists() {

        Reservation reservation = Reservation.builder()
                .id(UUID.randomUUID()).roomId(UUID.randomUUID()).status(ReservationStatus.APPROVED).quantity(1).build();
        ReservationResponse response = mock(ReservationResponse.class);

        when(repository.findReservationsByStatusBetween(
                eq(ReservationStatus.APPROVED), any(ZonedDateTime.class), any(ZonedDateTime.class), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(reservation), PAGE, 1));
        when(roomApi.findAll()).thenReturn(List.of());
        when(mapper.toResponse(reservation, "Sala não encontrada")).thenReturn(response);

        assertEquals(List.of(response), service.viewMonthlyReservations(PAGE).getContent());
    }

    @Test
    @DisplayName("Should use the room name snapshot when the room of the reservation no longer exists")
    void shouldUseRoomNameSnapshotWhenRoomNoLongerExists() {

        Reservation reservation = Reservation.builder()
                .id(UUID.randomUUID()).roomId(UUID.randomUUID()).roomName("Sala Removida")
                .status(ReservationStatus.APPROVED).quantity(1).build();
        ReservationResponse response = mock(ReservationResponse.class);

        when(repository.findReservationsByStatusBetween(
                eq(ReservationStatus.APPROVED), any(ZonedDateTime.class), any(ZonedDateTime.class), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(reservation), PAGE, 1));
        when(roomApi.findAll()).thenReturn(List.of());
        when(mapper.toResponse(reservation, "Sala Removida")).thenReturn(response);

        assertEquals(List.of(response), service.viewMonthlyReservations(PAGE).getContent());
    }

    // ------------------------------------------------------------------
    // myReservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should return the reservations of the logged user")
    void shouldReturnMyReservations() {

        UUID userId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        List<Reservation> reservations = List.of(Reservation.builder().id(UUID.randomUUID()).roomId(roomId).build());
        Page<Reservation> reservationPage = new PageImpl<>(reservations, PAGE, 1);
        Page<ReservationResponse> responses = new PageImpl<>(List.of(mock(ReservationResponse.class)), PAGE, 1);

        when(userApi.findByEmailOrRegistration("ana@senai.com.br"))
                .thenReturn(Optional.of(new UserSummary(userId, "Ana Docente", "ana@senai.com.br", Role.SENAI)));
        when(repository.findByRequesterIdOrderByStartAtDesc(userId, PAGE)).thenReturn(reservationPage);
        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala A")));
        when(mapper.toResponsePage(reservationPage, Map.of(roomId, "Sala A"), Map.of(), Map.of())).thenReturn(responses);

        Page<ReservationResponse> result = service.myReservations("ana@senai.com.br", PAGE);

        assertSame(responses, result);

        verify(repository).findByRequesterIdOrderByStartAtDesc(userId, PAGE);
        verifyNoInteractions(decisionRepository);
    }

    @Test
    @DisplayName("Should include rejection reasons for rejected reservations of the logged user")
    void shouldIncludeRejectionReasonsInMyReservations() {

        UUID userId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        UUID rejectedId = UUID.randomUUID();
        Reservation rejected = Reservation.builder()
                .id(rejectedId).roomId(roomId).status(ReservationStatus.REJECTED).build();
        Page<Reservation> reservationPage = new PageImpl<>(List.of(rejected), PAGE, 1);
        Page<ReservationResponse> responses = new PageImpl<>(List.of(mock(ReservationResponse.class)), PAGE, 1);

        when(userApi.findByEmailOrRegistration("ana@senai.com.br"))
                .thenReturn(Optional.of(new UserSummary(userId, "Ana Docente", "ana@senai.com.br", Role.SENAI)));
        when(repository.findByRequesterIdOrderByStartAtDesc(userId, PAGE)).thenReturn(reservationPage);
        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala A")));
        when(decisionRepository.findAllByReservation_IdInAndDecision(List.of(rejectedId), Decision.REJECTED))
                .thenReturn(List.of(ReservationDecision.builder()
                        .reservation(rejected)
                        .decision(Decision.REJECTED)
                        .rejectionReason("Sala em manutenção")
                        .build()));
        when(mapper.toResponsePage(
                reservationPage,
                Map.of(roomId, "Sala A"),
                Map.of(),
                Map.of(rejectedId, "Sala em manutenção")
        )).thenReturn(responses);

        Page<ReservationResponse> result = service.myReservations("ana@senai.com.br", PAGE);

        assertSame(responses, result);
        verify(decisionRepository).findAllByReservation_IdInAndDecision(List.of(rejectedId), Decision.REJECTED);
    }

    @Test
    @DisplayName("Should throw exception when the logged user is not found")
    void shouldThrowExceptionWhenLoggedUserIsNotFound() {

        when(userApi.findByEmailOrRegistration("ninguem@senai.com.br")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.myReservations("ninguem@senai.com.br", PAGE));

        verify(repository, never()).findByRequesterIdOrderByStartAtDesc(any(UUID.class), any(Pageable.class));
    }

    // ------------------------------------------------------------------
    // searchPendingReservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should return the SENAI requests that wait for the manager when the role is MANAGEMENT")
    void shouldReturnPendingSenaiReservationsForManagement() {

        UUID senaiUser = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        List<Reservation> pending = List.of(Reservation.builder().id(UUID.randomUUID()).roomId(roomId).build());
        List<ReservationResponse> responses = List.of(mock(ReservationResponse.class));

        when(userApi.findByRole("gestor@reservaai.local")).thenReturn("MANAGEMENT");
        when(userApi.findIdsByRole("SENAI")).thenReturn(List.of(senaiUser));
        when(repository.findByRoomIdIsNotNullAndStatusAndRequesterIdInOrderByStartAtDesc(
                ReservationStatus.PENDING_SENAI, List.of(senaiUser))).thenReturn(pending);
        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala A")));
        when(mapper.toResponseList(pending, Map.of(roomId, "Sala A"), Map.of())).thenReturn(responses);

        List<ReservationResponse> result = service.searchPendingReservations("gestor@reservaai.local");

        assertSame(responses, result);

        verify(repository, never()).findByRoomIdIsNotNullAndStatusOrderByStartAt(any(ReservationStatus.class));
    }

    @Test
    @DisplayName("Should return an empty list without querying reservations when there are no SENAI users")
    void shouldReturnEmptyListWhenThereAreNoSenaiUsers() {

        when(userApi.findByRole("gestor@reservaai.local")).thenReturn("MANAGEMENT");
        when(userApi.findIdsByRole("SENAI")).thenReturn(List.of());

        assertTrue(service.searchPendingReservations("gestor@reservaai.local").isEmpty());

        verify(repository, never()).findByRoomIdIsNotNullAndStatusAndRequesterIdInOrderByStartAtDesc(
                any(ReservationStatus.class), anyCollection());
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("Should return the reservations pre-approved by SENAI when the role is WEG")
    void shouldReturnPendingWegReservationsForWeg() {

        UUID roomId = UUID.randomUUID();
        List<Reservation> pending = List.of(Reservation.builder().id(UUID.randomUUID()).roomId(roomId).build());
        List<ReservationResponse> responses = List.of(mock(ReservationResponse.class));

        when(userApi.findByRole("weg@reservaai.local")).thenReturn("WEG");
        when(repository.findByRoomIdIsNotNullAndStatusOrderByStartAt(ReservationStatus.PENDING_WEG)).thenReturn(pending);
        when(roomApi.findAll()).thenReturn(List.of(new RoomSummary(roomId, 20, "Sala A")));
        when(mapper.toResponseList(pending, Map.of(roomId, "Sala A"), Map.of())).thenReturn(responses);

        List<ReservationResponse> result = service.searchPendingReservations("weg@reservaai.local");

        assertSame(responses, result);

        verify(userApi, never()).findIdsByRole(any(String.class));
    }

}
