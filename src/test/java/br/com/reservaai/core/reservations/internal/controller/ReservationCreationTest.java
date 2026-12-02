package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the reservation creation endpoint:
 * {@code POST /api/v1/reserves}, for both room and device reservations.
 * <p>
 * They run the whole stack (security filter chain, JWT filter, controller,
 * service and JPA repositories) against the in-memory database of the "test" profile.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationCreationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Pageable PAGE = PageRequest.of(0, 20);
    private static final String ENDPOINT = "/api/v1/reserves";
    private static final String ROOM_LOCATION = "Laboratório de Robótica";
    private static final String TABLET = "TABLET";
    private static final int TABLET_STOCK = 3;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User requester;
    private User other;
    private String token;
    private UUID roomId;
    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        requester = userRepository.save(user("Ana Docente", "ana@senai.com.br"));
        other = userRepository.save(user("Bruno Docente", "bruno@senai.com.br"));
        token = tokenOf(requester);

        roomId = roomRepository.save(Room.builder()
                .capacity(20)
                .location(ROOM_LOCATION)
                .build()).getId();

        List<Device> tablets = IntStream.rangeClosed(1, TABLET_STOCK)
                .mapToObj(i -> Device.builder()
                        .deviceCategories(DeviceCategories.TABLET)
                        .serialNumber("TAB-" + UUID.randomUUID())
                        .build())
                .toList();
        deviceRepository.saveAll(tablets);

        // Next business day (at least 3 days ahead), 09:00 to 11:00 in the system zone
        startAt = nextBusinessDay(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        endAt = startAt.plusHours(2);
    }

    // ------------------------------------------------------------------
    // Room reservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should create a PENDING room reservation with 201 Created")
    void shouldCreateRoomReservation() throws Exception {

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.requesterId").value(requester.getId().toString()))
                .andExpect(jsonPath("$.status").value(ReservationStatus.PENDING_SENAI.name()))
                .andExpect(jsonPath("$.roomId").value(roomId.toString()))
                .andExpect(jsonPath("$.roomName").value(ROOM_LOCATION))
                .andExpect(jsonPath("$.quantity").value(1))
                .andExpect(jsonPath("$.purpose").value("Aula de robótica"));

        List<Reservation> saved = reservationRepository.findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE).getContent();
        assertEquals(1, saved.size());
        assertEquals(ReservationStatus.PENDING_SENAI, saved.get(0).getStatus());
        assertEquals(roomId, saved.get(0).getRoomId());
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the room is already reserved in an overlapping period")
    void shouldRejectRoomAlreadyReserved() throws Exception {

        saveRoomReservation(other, ReservationStatus.APPROVED, startAt.plusHours(1), endAt.plusHours(1));

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), token)
                .andExpect(status().isConflict());

        assertEquals(0, reservationRepository.findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE).getTotalElements());
    }

    @Test
    @DisplayName("Should answer 409 Conflict when a PENDING reservation already holds the room")
    void shouldRejectRoomHeldByPendingReservation() throws Exception {

        saveRoomReservation(other, ReservationStatus.PENDING_SENAI, startAt, endAt);

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), token)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should allow the room when the overlapping reservation was cancelled")
    void shouldAllowRoomWhenOverlappingReservationWasCancelled() throws Exception {

        saveRoomReservation(other, ReservationStatus.CANCELLED, startAt, endAt);

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(ReservationStatus.PENDING_SENAI.name()));
    }

    @Test
    @DisplayName("Should allow back-to-back reservations of the same room")
    void shouldAllowAdjacentPeriods() throws Exception {

        saveRoomReservation(other, ReservationStatus.APPROVED, startAt.minusHours(2), startAt);

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), token)
                .andExpect(status().isCreated());
    }

    // ------------------------------------------------------------------
    // Device reservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should create an APPROVED device reservation with 201 Created")
    void shouldCreateDeviceReservation() throws Exception {

        create(deviceBody(TABLET, 2, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.requesterId").value(requester.getId().toString()))
                .andExpect(jsonPath("$.status").value(ReservationStatus.APPROVED.name()))
                .andExpect(jsonPath("$.deviceCategory").value(TABLET))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.roomId").doesNotExist())
                .andExpect(jsonPath("$.purpose").value("Atividade com tablets"));

        List<Reservation> saved = reservationRepository.findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE).getContent();
        assertEquals(1, saved.size());
        assertEquals(TABLET, saved.get(0).getDeviceCategory());
        assertEquals(2, saved.get(0).getQuantity());
    }

    @Test
    @DisplayName("Should allow reserving the whole stock of a device category")
    void shouldAllowReservingWholeStock() throws Exception {

        create(deviceBody(TABLET, TABLET_STOCK, startAt, endAt, "Prova prática"), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(TABLET_STOCK));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the quantity is greater than the free units")
    void shouldRejectQuantityAboveFreeUnits() throws Exception {

        saveDeviceReservation(other, ReservationStatus.APPROVED, 2, startAt, endAt);

        // 3 in stock - 2 already held = 1 free
        create(deviceBody(TABLET, 2, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isConflict());

        create(deviceBody(TABLET, 1, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Should answer 409 Conflict when there are no free units in the period")
    void shouldRejectWhenNoUnitIsFree() throws Exception {

        saveDeviceReservation(other, ReservationStatus.PENDING_SENAI, TABLET_STOCK, startAt, endAt);

        create(deviceBody(TABLET, 1, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should ignore cancelled reservations when counting the free units")
    void shouldIgnoreCancelledDeviceReservations() throws Exception {

        saveDeviceReservation(other, ReservationStatus.CANCELLED, TABLET_STOCK, startAt, endAt);

        create(deviceBody(TABLET, TABLET_STOCK, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Should ignore device reservations of other periods when counting the free units")
    void shouldIgnoreDeviceReservationsOfOtherPeriods() throws Exception {

        saveDeviceReservation(other, ReservationStatus.APPROVED, TABLET_STOCK, startAt.plusDays(1), endAt.plusDays(1));

        create(deviceBody(TABLET, TABLET_STOCK, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the device category has no registered units")
    void shouldRejectCategoryWithoutStock() throws Exception {

        create(deviceBody("NOTEBOOK", 1, startAt, endAt, "Atividade com notebooks"), token)
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when the quantity is missing")
    void shouldRejectDeviceReservationWithoutQuantity() throws Exception {

        create(deviceBody(TABLET, null, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when the quantity is less than 1")
    void shouldRejectDeviceReservationWithZeroQuantity() throws Exception {

        create(deviceBody(TABLET, 0, startAt, endAt, "Atividade com tablets"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    // ------------------------------------------------------------------
    // Rules shared by room and device reservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when neither room nor device category is informed")
    void shouldRejectRequestWithoutResource() throws Exception {

        create(body(null, null, null, startAt, endAt, "Sem recurso"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when both room and device category are informed")
    void shouldRejectRequestWithRoomAndDevice() throws Exception {

        create(body(roomId, TABLET, 1, startAt, endAt, "Recurso duplo"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when the reservation falls on a weekend")
    void shouldRejectWeekendReservation() throws Exception {

        ZonedDateTime saturday = ZonedDateTime.now(ZONE)
                .plusDays(3)
                .with(TemporalAdjusters.next(DayOfWeek.SATURDAY))
                .withHour(9).withMinute(0).withSecond(0).withNano(0);

        create(roomBody(roomId, saturday, saturday.plusHours(2), "Aula de reforço"), token)
                .andExpect(status().isUnprocessableEntity());

        create(deviceBody(TABLET, 1, saturday, saturday.plusHours(2), "Aula de reforço"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Should answer 422 Unprocessable Entity when the end is not after the start")
    void shouldRejectEndBeforeStart() throws Exception {

        create(roomBody(roomId, startAt, startAt.minusHours(1), "Período inválido"), token)
                .andExpect(status().isUnprocessableEntity());

        create(roomBody(roomId, startAt, startAt, "Período inválido"), token)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the start is in the past")
    void shouldRejectStartInThePast() throws Exception {

        ZonedDateTime past = nextBusinessDay(-10).withHour(9).withMinute(0).withSecond(0).withNano(0);

        create(roomBody(roomId, past, past.plusHours(2), "Aula passada"), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the purpose is blank")
    void shouldRejectBlankPurpose() throws Exception {

        create(roomBody(roomId, startAt, endAt, " "), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the period is missing")
    void shouldRejectMissingPeriod() throws Exception {

        create("""
                {"roomId": "%s", "purpose": "Sem período"}
                """.formatted(roomId), token)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the request has no token")
    void shouldRejectRequestWithoutToken() throws Exception {

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), null)
                .andExpect(status().isUnauthorized());

        assertEquals(0, reservationRepository.count());
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the token is not valid")
    void shouldRejectRequestWithInvalidToken() throws Exception {

        create(roomBody(roomId, startAt, endAt, "Aula de robótica"), "invalid-token")
                .andExpect(status().isUnauthorized());

        assertEquals(0, reservationRepository.count());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ResultActions create(String json, String bearerToken) throws Exception {
        var request = post(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (bearerToken != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);
        }
        return mockMvc.perform(request);
    }

    private String roomBody(UUID room, ZonedDateTime start, ZonedDateTime end, String purpose) {
        return body(room, null, null, start, end, purpose);
    }

    private String deviceBody(String category, Integer quantity, ZonedDateTime start, ZonedDateTime end, String purpose) {
        return body(null, category, quantity, start, end, purpose);
    }

    private String body(UUID room, String category, Integer quantity,
                        ZonedDateTime start, ZonedDateTime end, String purpose) {
        return """
                {
                  "roomId": %s,
                  "deviceCategory": %s,
                  "quantity": %s,
                  "startAt": "%s",
                  "endAt": "%s",
                  "purpose": "%s"
                }
                """.formatted(
                room == null ? "null" : "\"" + room + "\"",
                category == null ? "null" : "\"" + category + "\"",
                quantity == null ? "null" : quantity.toString(),
                start.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                end.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                purpose);
    }

    /**
     * First Monday-to-Friday day that is at least {@code minDaysAhead} days from now.
     */
    private ZonedDateTime nextBusinessDay(int minDaysAhead) {
        ZonedDateTime day = ZonedDateTime.now(ZONE).plusDays(minDaysAhead);
        while (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
            day = day.plusDays(1);
        }
        return day;
    }

    private Reservation saveRoomReservation(User owner, ReservationStatus status, ZonedDateTime start, ZonedDateTime end) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(owner.getId())
                .status(status)
                .roomId(roomId)
                .quantity(1)
                .startAt(start)
                .endAt(end)
                .purpose("Reserva existente")
                .build());
    }

    private Reservation saveDeviceReservation(User owner, ReservationStatus status, int quantity,
                                              ZonedDateTime start, ZonedDateTime end) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(owner.getId())
                .status(status)
                .deviceCategory(TABLET)
                .quantity(quantity)
                .startAt(start)
                .endAt(end)
                .purpose("Reserva existente")
                .build());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private User user(String name, String email) {
        return User.builder()
                .name(name)
                .email(email)
                .registration("REG-" + email.substring(0, email.indexOf('@')).toUpperCase())
                .passwordHash("{noop}123456")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
