package br.com.reservaai.core.reservations.internal.controller;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.reservations.ReservationCancelledEvent;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the administrative cancellation of approved room
 * reservations (US-17): {@code DELETE /api/v1/reserves/rooms/{id}/approved}.
 * <p>
 * They run the whole stack (security filter chain, JWT filter, controller,
 * service and JPA repository) against the in-memory database of the "test" profile.
 * Only users with the WEG role may cancel an approved room reservation, even one
 * created by another user.
 * </p>
 *
 * @author gabriel_behling
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class ApprovedRoomReservationCancellationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ENDPOINT = "/api/v1/reserves/rooms/%s/approved";
    private static final String ROOM_LOCATION = "Laboratório de Robótica";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ApplicationEvents applicationEvents;

    private User wegEmployee;
    private User requester;
    private User senaiUser;
    private User manager;
    private String wegToken;
    private String senaiToken;
    private String managerToken;
    private UUID roomId;
    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        wegEmployee = userRepository.save(user("Wanda WEG", "wanda@weg.com.br", Role.WEG));
        requester = userRepository.save(user("Ana Docente", "ana@senai.com.br", Role.SENAI));
        senaiUser = userRepository.save(user("Bruno Docente", "bruno@senai.com.br", Role.SENAI));
        manager = userRepository.save(user("Marta Gerente", "marta@weg.com.br", Role.MANAGEMENT));

        wegToken = tokenOf(wegEmployee);
        senaiToken = tokenOf(senaiUser);
        managerToken = tokenOf(manager);

        // The service resolves the room name, so the room must really exist
        roomId = roomRepository.save(Room.builder()
                .capacity(20)
                .location(ROOM_LOCATION)
                .build()).getId();
        startAt = ZonedDateTime.now(ZONE).plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        endAt = startAt.plusHours(2);
    }

    @Test
    @DisplayName("Should cancel with 200 OK, release the room period and publish the event when a WEG employee cancels another user's approved reservation")
    void shouldCancelApprovedRoomReservationAsWeg() throws Exception {

        Reservation reservation = saveRoomReservation(requester, ReservationStatus.APPROVED);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservation.getId().toString()))
                .andExpect(jsonPath("$.requesterId").value(requester.getId().toString()))
                .andExpect(jsonPath("$.status").value(ReservationStatus.CANCELLED.name()))
                .andExpect(jsonPath("$.roomId").value(roomId.toString()))
                .andExpect(jsonPath("$.roomName").value(ROOM_LOCATION));

        assertEquals(ReservationStatus.CANCELLED, findStatus(reservation.getId()));
        assertFalse(reservationRepository.existsRoomConflict(roomId, ReservationStatus.BLOCKING, startAt, endAt),
                "The cancelled reservation must stop blocking the room period");

        long events = applicationEvents.stream(ReservationCancelledEvent.class)
                .filter(event -> event.reservationId().equals(reservation.getId()))
                .count();
        assertEquals(1, events,
                "A ReservationCancelledEvent must be published for the notification module");
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the request has no token")
    void shouldRejectRequestWithoutToken() throws Exception {

        Reservation reservation = saveRoomReservation(requester, ReservationStatus.APPROVED);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId())))
                .andExpect(status().isUnauthorized());

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when the user does not have the WEG role")
    void shouldRejectNonWegUsers() throws Exception {

        Reservation senaiReservation = saveRoomReservation(requester, ReservationStatus.APPROVED);
        Reservation managerReservation = saveRoomReservation(requester, ReservationStatus.APPROVED);

        mockMvc.perform(delete(ENDPOINT.formatted(senaiReservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senaiToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete(ENDPOINT.formatted(managerReservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        assertEquals(ReservationStatus.APPROVED, findStatus(senaiReservation.getId()));
        assertEquals(ReservationStatus.APPROVED, findStatus(managerReservation.getId()));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the reservation does not exist")
    void shouldFailWhenReservationDoesNotExist() throws Exception {

        mockMvc.perform(delete(ENDPOINT.formatted(UUID.randomUUID()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso não encontrado!"));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the room reservation is not APPROVED")
    void shouldFailWhenReservationIsNotApproved() throws Exception {

        Reservation pending = saveRoomReservation(requester, ReservationStatus.PENDING_SENAI);
        Reservation cancelled = saveRoomReservation(requester, ReservationStatus.CANCELLED);

        mockMvc.perform(delete(ENDPOINT.formatted(pending.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(delete(ENDPOINT.formatted(cancelled.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(ReservationStatus.PENDING_SENAI, findStatus(pending.getId()));
        assertEquals(ReservationStatus.CANCELLED, findStatus(cancelled.getId()));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the reservation is not a room reservation")
    void shouldFailWhenReservationIsNotARoom() throws Exception {

        Reservation deviceReservation = reservationRepository.save(Reservation.builder()
                .requesterId(requester.getId())
                .status(ReservationStatus.APPROVED)
                .deviceCategory("TABLET")
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Atividade com tablets")
                .build());

        mockMvc.perform(delete(ENDPOINT.formatted(deviceReservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(ReservationStatus.APPROVED, findStatus(deviceReservation.getId()));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the approved room reservation is from a past day")
    void shouldFailWhenApprovedReservationIsFromPastDay() throws Exception {

        ZonedDateTime pastStart = ZonedDateTime.now(ZONE).minusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Reservation reservation = reservationRepository.save(Reservation.builder()
                .requesterId(requester.getId())
                .status(ReservationStatus.APPROVED)
                .roomId(roomId)
                .quantity(1)
                .startAt(pastStart)
                .endAt(pastStart.plusHours(2))
                .purpose("Aula passada")
                .build());

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    /**
     * Persists a room reservation requested by the given user.
     */
    private Reservation saveRoomReservation(User requester, ReservationStatus status) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(requester.getId())
                .status(status)
                .roomId(roomId)
                .quantity(1)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Aula de robótica")
                .build());
    }

    /**
     * Reads the status directly from the database, even if the transaction
     * of the test has been marked for rollback by a handled exception.
     */
    private ReservationStatus findStatus(UUID id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Reserva não encontrada: " + id))
                .getStatus();
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private User user(String name, String email, Role role) {
        return User.builder()
                .name(name)
                .email(email)
                .registration("REG-" + email.substring(0, email.indexOf('@')).toUpperCase())
                .passwordHash("{noop}123456")
                .role(role)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
