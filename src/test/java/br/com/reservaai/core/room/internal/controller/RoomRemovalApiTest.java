package br.com.reservaai.core.room.internal.controller;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
 * Integration tests of the room removal endpoint (RN-9): {@code DELETE /api/v1/rooms/{id}}.
 * <p>
 * The tests run the whole stack (security filter chain, JWT filter, controller, service and JPA
 * repositories) against the in-memory database of the "test" profile. Reservations are seeded
 * directly through {@link ReservationRepository} so that the removal guard can be exercised
 * without going through the reservation creation flow.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomRemovalApiTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ENDPOINT = "/api/v1/rooms/%s";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JwtTokenService jwtTokenService;

    private UUID requesterId;
    private String wegToken;

    @BeforeEach
    void setUp() {
        User weg = userRepository.save(user("Operador WEG", "weg.room.removal@matriz.test",
                "REG-WEG-ROOM-REMOVAL", Role.WEG));
        User requester = userRepository.save(user("Professor SENAI", "senai.room.removal@matriz.test",
                "REG-SENAI-ROOM-REMOVAL", Role.SENAI));

        requesterId = requester.getId();
        wegToken = tokenOf(weg);
    }

    @Test
    @DisplayName("Should answer 400 and keep the room when it has an active APPROVED reservation")
    void shouldRejectRemovalWhenRoomHasActiveApprovedReservation() throws Exception {

        UUID roomId = saveRoom("Sala com reserva ativa");
        saveRoomReservation(roomId, ReservationStatus.APPROVED,
                ZonedDateTime.now(ZONE).minusHours(1),
                ZonedDateTime.now(ZONE).plusHours(2));

        remove(roomId)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição inválida!"));

        assertTrue(roomRepository.existsById(roomId), "The room with an active reservation must not be deleted");
    }

    @Test
    @DisplayName("Should answer 204 and delete the room when its only reservation is CANCELLED")
    void shouldRemoveRoomWhenOnlyReservationIsCancelled() throws Exception {

        UUID roomId = saveRoom("Sala com reserva cancelada");
        saveRoomReservation(roomId, ReservationStatus.CANCELLED,
                ZonedDateTime.now(ZONE).minusHours(2),
                ZonedDateTime.now(ZONE).plusHours(1));

        remove(roomId)
                .andExpect(status().isNoContent());

        assertFalse(roomRepository.existsById(roomId), "A cancelled reservation must not block the removal");
    }

    @Test
    @DisplayName("Should answer 204 and delete the room when its only reservation has already ended")
    void shouldRemoveRoomWhenOnlyReservationIsPast() throws Exception {

        UUID roomId = saveRoom("Sala com reserva passada");
        saveRoomReservation(roomId, ReservationStatus.APPROVED,
                ZonedDateTime.now(ZONE).minusDays(3),
                ZonedDateTime.now(ZONE).minusDays(1));

        remove(roomId)
                .andExpect(status().isNoContent());

        assertFalse(roomRepository.existsById(roomId), "A past reservation must not block the removal");
    }

    @Test
    @DisplayName("Should keep the room name in the reservations after the room is removed")
    void shouldKeepRoomNameInReservationsAfterRemoval() throws Exception {

        String location = "Sala removida " + UUID.randomUUID();
        UUID roomId = roomRepository.save(Room.builder()
                .capacity(20)
                .location(location)
                .build()).getId();
        Reservation reservation = saveRoomReservation(roomId, ReservationStatus.APPROVED,
                ZonedDateTime.now(ZONE).minusDays(3),
                ZonedDateTime.now(ZONE).minusDays(1));

        remove(roomId)
                .andExpect(status().isNoContent());

        entityManager.flush();
        entityManager.clear();

        assertEquals(location, reservationRepository.findById(reservation.getId())
                .orElseThrow()
                .getRoomName());
    }

    private ResultActions remove(UUID roomId) throws Exception {
        return mockMvc.perform(delete(ENDPOINT.formatted(roomId))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken));
    }

    private UUID saveRoom(String location) {
        return roomRepository.save(Room.builder()
                .capacity(20)
                .location(location + " " + UUID.randomUUID())
                .build()).getId();
    }

    private Reservation saveRoomReservation(UUID roomId, ReservationStatus status,
                                            ZonedDateTime startAt, ZonedDateTime endAt) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(requesterId)
                .roomId(roomId)
                .status(status)
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Reserva existente")
                .build());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private User user(String name, String email, String registration, Role role) {
        return User.builder()
                .name(name)
                .email(email)
                .registration(registration)
                .passwordHash("{noop}123456")
                .role(role)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
