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
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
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
 * Integration tests of the tablet reservation cancellation endpoint (US-13):
 * {@code DELETE /api/v1/reserves/devices/{id}}.
 * <p>
 * Tablets are handled by the generic device cancellation flow shared with US-14,
 * so this suite exercises it with the TABLET category and proves the reserved
 * quantity is released back to the tablet stock. They run the whole stack
 * (security filter chain, JWT filter, controller, service and JPA repository)
 * against the in-memory database of the "test" profile.
 * </p>
 *
 * @author gabriel_behling
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationTabletCancellationTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ENDPOINT = "/api/v1/reserves/devices/%s";
    private static final String CATEGORY = DeviceCategories.TABLET.name();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User owner;
    private User intruder;
    private String ownerToken;
    private String intruderToken;
    private ZonedDateTime startAt;
    private ZonedDateTime endAt;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(user("Carla Docente", "carla@senai.com.br"));
        intruder = userRepository.save(user("Diego Docente", "diego@senai.com.br"));

        ownerToken = tokenOf(owner);
        intruderToken = tokenOf(intruder);

        // Stock of tablets used to measure the quantity released by the cancellation
        deviceRepository.saveAll(IntStream.range(0, 5)
                .mapToObj(i -> device("TB-000" + i))
                .toList());

        startAt = ZonedDateTime.now(ZONE).plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
        endAt = startAt.plusHours(2);
    }

    @Test
    @DisplayName("Should cancel with 200 OK and release the reserved quantity to the tablet stock when the reservation belongs to the user")
    void shouldCancelOwnTabletReservation() throws Exception {

        Reservation reservation = saveTabletReservation(owner, ReservationStatus.PENDING_WEG, 3);
        assertEquals(3, reservedUnits(), "The PENDING reservation must hold 3 tablets before the cancellation");

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservation.getId().toString()))
                .andExpect(jsonPath("$.requesterId").value(owner.getId().toString()))
                .andExpect(jsonPath("$.status").value(ReservationStatus.CANCELLED.name()))
                .andExpect(jsonPath("$.deviceCategory").value(CATEGORY));

        assertEquals(ReservationStatus.CANCELLED, findStatus(reservation.getId()));
        assertEquals(0, reservedUnits(), "The cancelled reservation must release its quantity back to the tablet stock");
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when the request has no token")
    void shouldRejectTabletCancellationWithoutToken() throws Exception {

        Reservation reservation = saveTabletReservation(owner, ReservationStatus.APPROVED, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId())))
                .andExpect(status().isUnauthorized());

        assertEquals(ReservationStatus.APPROVED, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when the tablet reservation belongs to another user")
    void shouldRejectTabletCancellationOfAnotherUser() throws Exception {

        Reservation reservation = saveTabletReservation(owner, ReservationStatus.PENDING_WEG, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + intruderToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"));

        assertEquals(ReservationStatus.PENDING_WEG, findStatus(reservation.getId()));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the tablet reservation does not exist")
    void shouldFailWhenTabletReservationDoesNotExist() throws Exception {

        mockMvc.perform(delete(ENDPOINT.formatted(UUID.randomUUID()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso não encontrado!"));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the tablet reservation was already cancelled")
    void shouldFailWhenCancellingAlreadyCancelledTabletReservation() throws Exception {

        Reservation reservation = saveTabletReservation(owner, ReservationStatus.CANCELLED, 1);

        mockMvc.perform(delete(ENDPOINT.formatted(reservation.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(ReservationStatus.CANCELLED, findStatus(reservation.getId()));
    }

    /**
     * Persists a tablet reservation requested by the given user.
     */
    private Reservation saveTabletReservation(User requester, ReservationStatus status, int quantity) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(requester.getId())
                .status(status)
                .deviceCategory(CATEGORY)
                .quantity(quantity)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Uso em aula de mobile")
                .build());
    }

    /**
     * Quantity of tablet units currently held by blocking reservations in the period,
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
                .deviceCategories(DeviceCategories.TABLET)
                .serialNumber(serialNumber)
                .build();
    }
}
