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
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the device reservation cancellation endpoint (US-14):
 * {@code DELETE /api/v1/reserves/devices/{id}}.
 * <p>
 * They run the whole stack (security filter chain, JWT filter, controller,
 * service and JPA repository) against the in-memory database of the "test" profile.
 * </p>
 *
 * @author gabriel_behling
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationDeviceCancellationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ENDPOINT = "/api/v1/reserves/devices/%s";
    private static final String CATEGORY = DeviceCategories.NOTEBOOK.name();
    private static final String ROOM_LOCATION = "Laboratório de Robótica";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User owner;
    private User intruder;
    private String ownerToken;
    private String intruderToken;
    private UUID roomId;
    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(user("Ana Docente", "ana@senai.com.br"));
        intruder = userRepository.save(user("Bruno Docente", "bruno@senai.com.br"));

        ownerToken = tokenOf(owner);
        intruderToken = tokenOf(intruder);

        // Stock of notebooks used to measure the quantity released by the cancellation
        deviceRepository.saveAll(IntStream.range(0, 5)
                .mapToObj(i -> device("NB-000" + i))
                .toList());

        // The room is only needed to prove that room reservations cannot be cancelled here
        roomId = roomRepository.save(Room.builder()
                .capacity(20)
                .location(ROOM_LOCATION)
                .build()).getId();
        startAt = ZonedDateTime.now(ZONE).plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        endAt = startAt.plusHours(2);
    }

    @Test
    @DisplayName("Should cancel with 200 OK and release the reserved quantity to the stock when the reservation belongs to the user")
    void shouldCancelOwnDeviceReservation() throws Exception {

        Reservation reservation = saveDeviceReservation(owner, ReservationStatus.PENDING_SENAI, 2);
        assertEquals(2, reservedUnits(), "The PENDING reservation must hold 2 units before the cancellation");

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservation.getId().toString()))
                .andExpect(jsonPath("$.requesterId").value(owner.getId().toString()))
                .andExpect(jsonPath("$.status").value(ReservationStatus.CANCELLED.name()))
                .andExpect(jsonPath("$.deviceCategory").value(CATEGORY));

        assertEquals(ReservationStatus.CANCELLED, findStatus(reservation.getId()));
        assertEquals(0, reservedUnits(), "The cancelled reservation must release its quantity back to the stock");
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the request has no token")
    void shouldRejectRequestWithoutToken() throws Exception {

        Reservation reservation = saveDeviceReservation(owner, ReservationStatus.APPROVED, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId())))
                .andExpect(status().isUnauthorized());

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the token is not valid")
    void shouldRejectRequestWithInvalidToken() throws Exception {

        Reservation reservation = saveDeviceReservation(owner, ReservationStatus.APPROVED, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when the reservation belongs to another user")
    void shouldRejectCancellationOfAnotherUser() throws Exception {

        Reservation reservation = saveDeviceReservation(owner, ReservationStatus.PENDING_SENAI, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"));

        assertEquals(ReservationStatus.PENDING_SENAI, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the reservation does not exist")
    void shouldFailWhenReservationDoesNotExist() throws Exception {

        mockMvc.perform(delete(ENDPOINT.formatted(UUID.randomUUID()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso não encontrado!"));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when a room reservation is cancelled through the device endpoint")
    void shouldFailWhenCancellingRoomAsDevice() throws Exception {

        Reservation roomReservation = saveRoomReservation(owner, ReservationStatus.PENDING_SENAI);

        mockMvc.perform(delete(ENDPOINT.formatted(roomReservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertEquals(ReservationStatus.PENDING_SENAI, findStatus(roomReservation.getId()));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the reservation was already cancelled")
    void shouldFailWhenReservationIsAlreadyCancelled() throws Exception {

        Reservation reservation = saveDeviceReservation(owner, ReservationStatus.CANCELLED, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(ReservationStatus.CANCELLED, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the device reservation is from a past day")
    void shouldFailWhenDeviceReservationIsFromPastDay() throws Exception {

        ZonedDateTime pastStart = ZonedDateTime.now(ZONE).minusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Reservation reservation = reservationRepository.save(Reservation.builder()
                .requesterId(owner.getId())
                .status(ReservationStatus.APPROVED)
                .deviceCategory(CATEGORY)
                .quantity(2)
                .startAt(pastStart)
                .endAt(pastStart.plusHours(2))
                .purpose("Uso passado")
                .build());

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    /**
     * Persists a device reservation of the NOTEBOOK category requested by the given user.
     */
    private Reservation saveDeviceReservation(User requester, ReservationStatus status, int quantity) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(requester.getId())
                .status(status)
                .deviceCategory(CATEGORY)
                .quantity(quantity)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Uso em aula de programação")
                .build());
    }

    /**
     * Persists a room reservation requested by the given user, used to prove that
     * room reservations cannot be cancelled through the device endpoint.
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
     * Quantity of notebook units currently held by blocking reservations in the period,
     * i.e. the units unavailable from the total stock.
     */
    private long reservedUnits() {
        return reservationRepository.sumReservedQuantity(CATEGORY, ReservationStatus.BLOCKING, startAt, endAt);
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

    private Device device(String serialNumber) {
        return Device.builder()
                .deviceCategories(DeviceCategories.NOTEBOOK)
                .serialNumber(serialNumber)
                .build();
    }
}
