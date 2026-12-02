package br.com.reservaai.core.reservations.internal.controller;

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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationApprovalFlowTest {

    private static final String ENDPOINT =
            "/api/v1/reserves/rooms/%s/approval";

    private static final String APPROVE_BODY = """
            {"stage": "WEG", "decision": "APPROVED"}
            """;

    private static final String ZONE = "America/Sao_Paulo";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationDecisionRepository decisionRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User requester;
    private User senaiEmployee;
    private User wegEmployee;

    private String senaiToken;
    private String wegToken;

    private Room room;

    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        requester = userRepository.save(
                user(
                        "Requester",
                        "requester@test.com",
                        Role.SENAI
                )
        );

        senaiEmployee = userRepository.save(
                user(
                        "SENAI Employee",
                        "senai@test.com",
                        Role.SENAI
                )
        );

        wegEmployee = userRepository.save(
                user(
                        "WEG Employee",
                        "weg@test.com",
                        Role.WEG
                )
        );

        senaiToken = tokenOf(senaiEmployee);
        wegToken = tokenOf(wegEmployee);

        room = roomRepository.save(
                Room.builder()
                        .capacity(24)
                        .location("Sala 201")
                        .build()
        );

        ZonedDateTime start =
                ZonedDateTime.now(ZoneId.of(ZONE))
                        .plusDays(1)
                        .withHour(10)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

        startAt = start;
        endAt = start.plusHours(1);
    }

    @Test
    void shouldApproveReservationAfterSenaiApproval() throws Exception {
        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        // Act
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isOk());

        // Assert - reservation status
        Reservation updatedReservation =
                reservationRepository.findById(reservation.getId())
                        .orElseThrow();

        assertThat(updatedReservation.getStatus())
                .isEqualTo(ReservationStatus.APPROVED);

        // Assert - decisions
        List<ReservationDecision> decisions =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                );

        assertThat(decisions)
                .hasSize(2);

        ReservationDecision savedSenaiDecision =
                decisions.stream()
                        .filter(d -> d.getStage() == ApprovalStage.MANAGEMENT)
                        .findFirst()
                        .orElseThrow();

        assertThat(savedSenaiDecision.getDecision())
                .isEqualTo(Decision.APPROVED);

        assertThat(savedSenaiDecision.getDecidedBy())
                .isEqualTo(senaiEmployee.getId());

        assertThat(savedSenaiDecision.getDecidedAt())
                .isNotNull();

        ReservationDecision wegDecision =
                decisions.stream()
                        .filter(d -> d.getStage() == ApprovalStage.WEG)
                        .findFirst()
                        .orElseThrow();

        assertThat(wegDecision.getDecision())
                .isEqualTo(Decision.APPROVED);

        assertThat(wegDecision.getDecidedBy())
                .isEqualTo(wegEmployee.getId());

        assertThat(wegDecision.getDecidedAt())
                .isNotNull();

        assertThat(wegDecision.getRejectionReason())
                .isNull();
    }

    @Test
    void shouldReturnUnauthorizedWhenNoTokenIsProvided() throws Exception {
        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                )
                .andExpect(status().isUnauthorized());

        // Reservation must remain unchanged
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.PENDING_WEG);

        // Only SENAI's previous decision should exist
        assertThat(
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                )
        ).hasSize(1);
    }

    @Test
    void shouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {
        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer invalid-token"
                                )
                )
                .andExpect(status().isUnauthorized());

        // Reservation must remain unchanged
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.PENDING_WEG);

        // No WEG decision should be created
        assertThat(
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                )
        ).hasSize(1);
    }

    @Test
    void shouldReturnForbiddenWhenSenaiEmployeeAttemptsWegApproval()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + senaiToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isForbidden());

        // Reservation must remain pending WEG
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.PENDING_WEG);

        // No additional decision should have been created
        List<ReservationDecision> decisions =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                );

        assertThat(decisions)
                .hasSize(1);

        assertThat(decisions.getFirst().getStage())
                .isEqualTo(ApprovalStage.MANAGEMENT);
    }

    @Test
    void shouldReturnNotFoundWhenReservationDoesNotExist()
            throws Exception {

        // Arrange
        UUID reservationId = UUID.randomUUID();

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservationId))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error")
                        .value("Recurso não encontrado!"));

        // There must be no decisions for a nonexistent reservation
        assertThat(
                decisionRepository.findAllByReservation_Id(
                        reservationId
                )
        ).isEmpty();
    }

    @Test
    void shouldReturnConflictWhenReservationIsAlreadyApproved()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.APPROVED
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        saveDecision(
                reservation,
                ApprovalStage.WEG,
                Decision.APPROVED,
                wegEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isConflict());

        // Status must remain APPROVED
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.APPROVED);

        // No duplicate WEG decision
        List<ReservationDecision> decisions =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                );

        assertThat(decisions)
                .hasSize(2);

        assertThat(
                decisions.stream()
                        .filter(d -> d.getStage() == ApprovalStage.WEG)
                        .count()
        ).isEqualTo(1);
    }

    @Test
    void shouldReturnConflictWhenReservationIsRejected()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.REJECTED
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.REJECTED,
                senaiEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isConflict());

        // Status must remain REJECTED
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.REJECTED);

        // No WEG decision should be created
        List<ReservationDecision> decisions =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                );

        assertThat(decisions)
                .hasSize(1);

        assertThat(decisions.getFirst().getDecision())
                .isEqualTo(Decision.REJECTED);
    }

    @Test
    void shouldReturnConflictWhenReservationIsCancelled()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.CANCELLED
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isConflict());

        // Status must remain CANCELLED
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.CANCELLED);

        // No decision should be created
        assertThat(
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                )
        ).isEmpty();
    }

    @Test
    void shouldReturnConflictWhenSenaiApprovalDoesNotExist()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        // Deliberately do NOT create SENAI approval.

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isConflict());

        // Reservation must remain pending WEG
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.PENDING_WEG);

        // No decision should have been created
        assertThat(
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                )
        ).isEmpty();
    }

    @Test
    void shouldReturnConflictWhenSenaiRejectedReservation()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.REJECTED
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.REJECTED,
                senaiEmployee.getId()
        );

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isConflict());

        // Reservation must remain rejected
        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.REJECTED);

        // Only SENAI's rejection should exist
        List<ReservationDecision> decisions =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                );

        assertThat(decisions)
                .hasSize(1);

        ReservationDecision decision =
                decisions.getFirst();

        assertThat(decision.getStage())
                .isEqualTo(ApprovalStage.MANAGEMENT);

        assertThat(decision.getDecision())
                .isEqualTo(Decision.REJECTED);

        assertThat(decision.getDecidedBy())
                .isEqualTo(senaiEmployee.getId());
    }

    @Test
    void shouldNotCreateDecisionWhenAuthorizationFails()
            throws Exception {

        // Arrange
        Reservation reservation = saveReservation(
                ReservationStatus.PENDING_WEG
        );

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        int decisionsBefore =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                ).size();

        // Act
        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + senaiToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE_BODY)
                )
                .andExpect(status().isForbidden());

        // Assert
        int decisionsAfter =
                decisionRepository.findAllByReservation_Id(
                        reservation.getId()
                ).size();

        assertThat(decisionsAfter)
                .isEqualTo(decisionsBefore);

        assertThat(findStatus(reservation.getId()))
                .isEqualTo(ReservationStatus.PENDING_WEG);
    }

    @Test
    void shouldReturnRejectionReasonInMyReservationsAfterRejection() throws Exception {
        Reservation reservation = saveReservation(ReservationStatus.PENDING_WEG);

        saveDecision(
                reservation,
                ApprovalStage.MANAGEMENT,
                Decision.APPROVED,
                senaiEmployee.getId()
        );

        mockMvc.perform(
                        patch(ENDPOINT.formatted(reservation.getId()))
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"stage": "WEG", "decision": "REJECTED", "rejectionReason": "Conflito com evento interno"}
                                        """)
                )
                .andExpect(status().isOk());

        mockMvc.perform(
                        get("/api/v1/reserves/my-reservations")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOf(requester))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(reservation.getId().toString()))
                .andExpect(jsonPath("$.content[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.content[0].rejectionReason").value("Conflito com evento interno"));
    }

    private Reservation saveReservation(ReservationStatus status) {
        Reservation reservation = new Reservation();

        reservation.setRequesterId(requester.getId());
        reservation.setStatus(status);
        reservation.setRoomId(room.getId());
        reservation.setQuantity(1);
        reservation.setStartAt(startAt);
        reservation.setEndAt(endAt);
        reservation.setPurpose("Integration test");

        return reservationRepository.saveAndFlush(reservation);
    }

    private ReservationDecision saveDecision(
            Reservation reservation,
            ApprovalStage stage,
            Decision decision,
            UUID decidedByUserId
    ) {
        ReservationDecision reservationDecision =
                new ReservationDecision();

        reservationDecision.setReservation(reservation);
        reservationDecision.setStage(stage);
        reservationDecision.setDecision(decision);
        reservationDecision.setDecidedBy(decidedByUserId);
        reservationDecision.setDecidedAt(ZonedDateTime.now());

        return decisionRepository.saveAndFlush(
                reservationDecision
        );
    }

    private ReservationStatus findStatus(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow()
                .getStatus();
    }

    private String tokenOf(User user) {
        UserDetailsImpl userDetails = new UserDetailsImpl(user);

        return jwtTokenService.generateToken(userDetails);
    }

    private User user(
            String name,
            String email,
            Role role
    ) {
        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setRegistration(String.valueOf(Math.abs(email.hashCode())));
        user.setPasswordHash("{noop}123456");
        user.setRole(role);
        user.setCreatedAt(java.time.LocalDateTime.now());

        return user;
    }
}