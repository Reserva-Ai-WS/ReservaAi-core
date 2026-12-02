package br.com.reservaai.core.identity.internal.user.controller;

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
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the user removal rules RN-16 (an ADMIN cannot delete
 * their own account) and RN-17 (removing a user also removes their reservations
 * and decisions), exercised through {@code DELETE /api/v1/users/{id}}.
 * <p>
 * The whole stack is used (security filter chain, JWT filter, controller,
 * service, the synchronous {@code UserRemovedEvent} listener and JPA
 * repositories) against the in-memory database of the "test" profile. The
 * persistence context is cleared before checking the bulk deletes issued by
 * the listener.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserRemovalRulesTest {

    private static final String ENDPOINT = "/api/v1/users/{id}";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final Pageable PAGE = PageRequest.of(0, 20);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private ReservationDecisionRepository decisionRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private EntityManager entityManager;

    private User admin;
    private User target;
    private String adminToken;

    @BeforeEach
    void setUp() {
        admin = userRepository.save(User.builder()
                .name("Admin Remoção")
                .email("admin.remocao@senai.br")
                .registration("92001")
                .passwordHash("{noop}123456")
                .role(Role.ADMIN)
                .createdAt(LocalDateTime.now())
                .build());

        target = userRepository.save(User.builder()
                .name("Usuário Alvo")
                .email("alvo.remocao@weg.net")
                .registration("92002")
                .passwordHash("{noop}123456")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build());

        adminToken = jwtTokenService.generateToken(new UserDetailsImpl(admin));
    }

    @Test
    @DisplayName("RN-16: an ADMIN deleting their own account answers 403 and keeps the user")
    void deletingOwnAccountIsForbidden() throws Exception {
        remove(admin.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"))
                .andExpect(jsonPath("$.message").value("Você não pode excluir a própria conta."));

        assertTrue(userRepository.findByEmail(admin.getEmail()).isPresent());
    }

    @Test
    @DisplayName("RN-16: an ADMIN deleting a different user answers 204")
    void deletingDifferentUserSucceeds() throws Exception {
        remove(target.getId()).andExpect(status().isNoContent());

        assertTrue(userRepository.findByEmail(target.getEmail()).isEmpty());
        assertTrue(userRepository.findByEmail(admin.getEmail()).isPresent());
    }

    @Test
    @DisplayName("RN-17: removing a user also deletes their reservations and decisions")
    void removingUserDeletesReservationsAndDecisions() throws Exception {
        ZonedDateTime startAt = ZonedDateTime.now(ZONE).plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);
        ZonedDateTime endAt = startAt.plusHours(2);

        Reservation reservation = reservationRepository.save(Reservation.builder()
                .requesterId(target.getId())
                .status(ReservationStatus.PENDING_WEG)
                .roomId(UUID.randomUUID())
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Reserva do usuário removido")
                .build());
        ReservationDecision decision = decisionRepository.save(ReservationDecision.builder()
                .reservation(reservation)
                .stage(ApprovalStage.WEG)
                .decision(Decision.APPROVED)
                .decidedBy(admin.getId())
                .decidedAt(ZonedDateTime.now(ZONE))
                .build());

        Reservation keptReservation = reservationRepository.save(Reservation.builder()
                .requesterId(admin.getId())
                .status(ReservationStatus.PENDING_SENAI)
                .roomId(UUID.randomUUID())
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Reserva que deve permanecer")
                .build());

        assertTrue(reservationRepository.findByRequesterIdOrderByStartAtDesc(target.getId(), PAGE).hasContent());
        assertFalse(decisionRepository.findAllByReservation_Id(reservation.getId()).isEmpty());

        remove(target.getId()).andExpect(status().isNoContent());

        // Flush the pending deletes first, then drop the stale persistence context
        // left by the bulk @Modifying queries issued by the listener.
        entityManager.flush();
        entityManager.clear();

        assertTrue(userRepository.findByEmail(target.getEmail()).isEmpty());
        assertTrue(reservationRepository.findByRequesterIdOrderByStartAtDesc(target.getId(), PAGE).isEmpty());
        assertTrue(reservationRepository.findById(reservation.getId()).isEmpty());
        assertTrue(decisionRepository.findById(decision.getId()).isEmpty());
        assertTrue(decisionRepository.findAllByReservation_Id(reservation.getId()).isEmpty());

        assertEquals(1, reservationRepository.findByRequesterIdOrderByStartAtDesc(admin.getId(), PAGE).getTotalElements());
        assertTrue(reservationRepository.findById(keptReservation.getId()).isPresent());
    }

    private ResultActions remove(UUID id) throws Exception {
        return mockMvc.perform(delete(ENDPOINT, id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken));
    }
}
