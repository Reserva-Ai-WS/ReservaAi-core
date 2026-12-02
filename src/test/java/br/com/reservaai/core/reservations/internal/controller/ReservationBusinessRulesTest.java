package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.entity.ReservationDecision;
import br.com.reservaai.core.reservations.internal.repository.ReservationDecisionRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the reservation business rules enforced by
 * {@code ReservationService} through {@code POST /api/v1/reserves} and
 * {@code PATCH /api/v1/reserves/rooms/{id}/approval}.
 * <p>
 * The whole stack is exercised (security filter chain, JWT filter, controller,
 * service and JPA repositories) against the in-memory database of the "test" profile.
 * Each test rolls back its writes, so users, rooms and reservations are isolated.
 * </p>
 *
 * @author Enzo Venturi
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationBusinessRulesTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final Pageable PAGE = PageRequest.of(0, 20);
    private static final String CREATE_ENDPOINT = "/api/v1/reserves";
    private static final String APPROVAL_ENDPOINT = "/api/v1/reserves/rooms/%s/approval";
    private static final String PURPOSE = "Reunião de testes";
    private static final String INVALID_CATEGORY = "NOTEBOOKS";
    private static final String REJECT_BODY = """
            {"stage": "WEG", "decision": "REJECTED"}
            """;
    private static final String APPROVE_BODY = """
            {"stage": "WEG", "decision": "APPROVED"}
            """;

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
    private ReservationDecisionRepository decisionRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private UUID roomId;
    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        Room room = roomRepository.save(Room.builder()
                .capacity(20)
                .location("Sala de Regras " + UUID.randomUUID())
                .build());
        roomId = room.getId();

        // Next business day (at least 3 days ahead), 09:00 to 11:00 in the system zone
        startAt = nextBusinessDay(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        endAt = startAt.plusHours(2);
    }

    // ------------------------------------------------------------------
    // Period rules
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 422 when startAt and endAt fall on different days")
    void shouldRejectReservationSpanningTwoDays() throws Exception {

        User requester = saveUser(Role.SENAI);

        // Both days must be business days, otherwise the weekend rule fires first.
        ZonedDateTime start = nextBusinessDay(3);
        while (start.getDayOfWeek() == DayOfWeek.FRIDAY) {
            start = start.plusDays(3);
        }
        start = start.withHour(9).withMinute(0).withSecond(0).withNano(0);
        ZonedDateTime end = start.plusDays(1).withHour(11).withMinute(0).withSecond(0).withNano(0);

        create(roomBody(roomId, start, end), tokenOf(requester))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("A reserva deve começar e terminar no mesmo dia."));

        assertEquals(0, reservationRepository.count());
    }

    @Test
    @DisplayName("Should answer 422 when the start is before 07:30")
    void shouldRejectReservationBeforeOpeningHours() throws Exception {

        User requester = saveUser(Role.SENAI);
        ZonedDateTime start = startAt.withHour(6).withMinute(0);
        ZonedDateTime end = startAt.withHour(8).withMinute(0);

        create(roomBody(roomId, start, end), tokenOf(requester))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("As reservas devem ser entre 07:30 e 21:45."));

        assertEquals(0, reservationRepository.count());
    }

    @Test
    @DisplayName("Should answer 422 when the end is after 21:45")
    void shouldRejectReservationAfterClosingHours() throws Exception {

        User requester = saveUser(Role.SENAI);
        ZonedDateTime start = startAt.withHour(20).withMinute(0);
        ZonedDateTime end = startAt.withHour(22).withMinute(0);

        create(roomBody(roomId, start, end), tokenOf(requester))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("As reservas devem ser entre 07:30 e 21:45."));

        assertEquals(0, reservationRepository.count());
    }

    @Test
    @DisplayName("Should answer 201 when the reservation uses the 07:30 to 21:45 boundary")
    void shouldAcceptReservationAtBusinessHourBoundaries() throws Exception {

        User requester = saveUser(Role.SENAI);
        ZonedDateTime start = startAt.withHour(7).withMinute(30);
        ZonedDateTime end = startAt.withHour(21).withMinute(45);

        create(roomBody(roomId, start, end), tokenOf(requester))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(ReservationStatus.PENDING_SENAI.name()))
                .andExpect(jsonPath("$.roomId").value(roomId.toString()));

        assertEquals(1, reservationRepository.count());
    }

    // ------------------------------------------------------------------
    // Resource rules
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 422 when the device category is not a known enum value")
    void shouldRejectInvalidDeviceCategory() throws Exception {

        User requester = saveUser(Role.SENAI);

        // There is stock for NOTEBOOK, but "NOTEBOOKS" is not a valid category name.
        deviceRepository.save(Device.builder()
                .deviceCategories(DeviceCategories.NOTEBOOK)
                .serialNumber("NB-" + UUID.randomUUID())
                .build());

        create(deviceBody(INVALID_CATEGORY, 1, startAt, endAt), tokenOf(requester))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message")
                        .value("A categoria de dispositivo informada não existe."));

        assertEquals(0, reservationRepository.count());
    }

    @Test
    @DisplayName("Should answer 404 when the informed room does not exist")
    void shouldRejectUnknownRoom() throws Exception {

        User requester = saveUser(Role.SENAI);
        UUID unknownRoomId = UUID.randomUUID();

        create(roomBody(unknownRoomId, startAt, endAt), tokenOf(requester))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Sala não encontrada!"));

        assertEquals(0, reservationRepository.count());
    }

    // ------------------------------------------------------------------
    // Initial status by requester profile (room reservations only)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should start a SENAI room reservation as PENDING_SENAI")
    void shouldStartSenaiRoomReservationAsPendingSenai() throws Exception {

        assertInitialStatus(Role.SENAI, ReservationStatus.PENDING_SENAI);
    }

    @Test
    @DisplayName("Should start a MANAGEMENT room reservation as PENDING_WEG")
    void shouldStartManagementRoomReservationAsPendingWeg() throws Exception {

        assertInitialStatus(Role.MANAGEMENT, ReservationStatus.PENDING_WEG);
    }

    @Test
    @DisplayName("Should start a WEG room reservation as APPROVED")
    void shouldStartWegRoomReservationAsApproved() throws Exception {

        assertInitialStatus(Role.WEG, ReservationStatus.APPROVED);
    }

    // ------------------------------------------------------------------
    // Approval rules
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 400 when a WEG rejection has no rejectionReason")
    void shouldRejectWegDecisionWithoutRejectionReason() throws Exception {

        User requester = saveUser(Role.MANAGEMENT);
        User wegEmployee = saveUser(Role.WEG);
        Reservation reservation = saveRoomReservation(requester, ReservationStatus.PENDING_WEG, startAt, endAt);

        approve(reservation.getId(), REJECT_BODY, tokenOf(wegEmployee))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Informe o motivo da recusa."));

        assertEquals(ReservationStatus.PENDING_WEG, findStatus(reservation.getId()));
        assertEquals(0, decisionRepository.findAllByReservation_Id(reservation.getId()).size());
    }

    @Test
    @DisplayName("Should let WEG approve a MANAGEMENT reservation without a SENAI decision")
    void shouldApproveManagementReservationWithoutSenaiDecision() throws Exception {

        User requester = saveUser(Role.MANAGEMENT);
        User wegEmployee = saveUser(Role.WEG);

        create(roomBody(roomId, startAt, endAt), tokenOf(requester))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(ReservationStatus.PENDING_WEG.name()));

        UUID reservationId = reservationRepository
                .findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE)
                .getContent().getFirst()
                .getId();

        approve(reservationId, APPROVE_BODY, tokenOf(wegEmployee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value(ApprovalStage.WEG.name()))
                .andExpect(jsonPath("$.decision").value(Decision.APPROVED.name()))
                .andExpect(jsonPath("$.reservationId").value(reservationId.toString()));

        assertEquals(ReservationStatus.APPROVED, findStatus(reservationId));

        List<ReservationDecision> decisions = decisionRepository.findAllByReservation_Id(reservationId);
        assertEquals(1, decisions.size());
        assertEquals(ApprovalStage.WEG, decisions.getFirst().getStage());
        assertEquals(Decision.APPROVED, decisions.getFirst().getDecision());
    }

    @Test
    @DisplayName("Should record the real approval stage and ignore the stage sent by the client")
    void shouldIgnoreStageSentByClient() throws Exception {

        User requester = saveUser(Role.SENAI);
        User manager = saveUser(Role.MANAGEMENT);

        create(roomBody(roomId, startAt, endAt), tokenOf(requester))
                .andExpect(status().isCreated());

        UUID reservationId = reservationRepository
                .findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE)
                .getContent().getFirst()
                .getId();

        approve(reservationId, APPROVE_BODY, tokenOf(manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value(ApprovalStage.MANAGEMENT.name()));

        assertEquals(ReservationStatus.PENDING_WEG, findStatus(reservationId));
        assertEquals(ApprovalStage.MANAGEMENT,
                decisionRepository.findAllByReservation_Id(reservationId).getFirst().getStage());
    }

    @Test
    @DisplayName("Should accept a decision without the stage field")
    void shouldAcceptDecisionWithoutStage() throws Exception {

        User requester = saveUser(Role.MANAGEMENT);
        User wegEmployee = saveUser(Role.WEG);

        create(roomBody(roomId, startAt, endAt), tokenOf(requester))
                .andExpect(status().isCreated());

        UUID reservationId = reservationRepository
                .findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE)
                .getContent().getFirst()
                .getId();

        approve(reservationId, """
                {"decision": "APPROVED"}
                """, tokenOf(wegEmployee))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value(ApprovalStage.WEG.name()));

        assertEquals(ReservationStatus.APPROVED, findStatus(reservationId));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void assertInitialStatus(Role role, ReservationStatus expected) throws Exception {

        User requester = saveUser(role);

        create(roomBody(roomId, startAt, endAt), tokenOf(requester))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(expected.name()))
                .andExpect(jsonPath("$.requesterId").value(requester.getId().toString()));

        List<Reservation> saved = reservationRepository.findByRequesterIdOrderByStartAtDesc(requester.getId(), PAGE).getContent();
        assertEquals(1, saved.size());
        assertEquals(expected, saved.getFirst().getStatus());
    }

    private ResultActions create(String json, String bearerToken) throws Exception {
        return mockMvc.perform(post(CREATE_ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions approve(UUID reservationId, String json, String bearerToken) throws Exception {
        return mockMvc.perform(patch(APPROVAL_ENDPOINT.formatted(reservationId))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String roomBody(UUID room, ZonedDateTime start, ZonedDateTime end) {
        return body(room, null, null, start, end);
    }

    private String deviceBody(String category, Integer quantity, ZonedDateTime start, ZonedDateTime end) {
        return body(null, category, quantity, start, end);
    }

    private String body(UUID room, String category, Integer quantity,
                        ZonedDateTime start, ZonedDateTime end) {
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
                start.format(DATE_TIME_FORMATTER),
                end.format(DATE_TIME_FORMATTER),
                PURPOSE);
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

    private User saveUser(Role role) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(User.builder()
                .name("Usuário " + role)
                .email(role.name().toLowerCase() + "-" + suffix + "@test.com")
                .registration("REG-" + suffix)
                .passwordHash(passwordEncoder.encode("123456"))
                .role(role)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private Reservation saveRoomReservation(User owner, ReservationStatus status,
                                            ZonedDateTime start, ZonedDateTime end) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(owner.getId())
                .status(status)
                .roomId(roomId)
                .quantity(1)
                .startAt(start)
                .endAt(end)
                .purpose(PURPOSE)
                .build());
    }

    private ReservationStatus findStatus(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow()
                .getStatus();
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
