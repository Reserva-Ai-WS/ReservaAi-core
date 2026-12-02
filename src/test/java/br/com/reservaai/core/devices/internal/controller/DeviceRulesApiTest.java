package br.com.reservaai.core.devices.internal.controller;

import br.com.reservaai.core.devices.enums.DeviceAvailability;
import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.reservations.enums.ReservationStatus;
import br.com.reservaai.core.reservations.internal.entity.Reservation;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the device management rules (RN-10 to RN-13) of
 * {@code /api/v1/devices}: the removal guard, the category restrictions by profile, the explicit
 * availability flag of PATCH and the validation of the serial numbers.
 * <p>
 * They run the whole stack (security filter chain, JWT filter, controller, service and JPA
 * repositories) against the in-memory database of the "test" profile. Serial numbers are always
 * exactly five digits and distinct per test so that the tests do not interfere with each other.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DeviceRulesApiTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String ENDPOINT = "/api/v1/devices";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    private UUID requesterId;
    private String wegToken;
    private String managementToken;

    @BeforeEach
    void setUp() {
        User weg = userRepository.save(user("Operador WEG", "weg.device.rules@matriz.test",
                "REG-WEG-DEVICE-RULES", Role.WEG));
        User management = userRepository.save(user("Gestor", "management.device.rules@matriz.test",
                "REG-MANAGEMENT-DEVICE-RULES", Role.MANAGEMENT));
        User requester = userRepository.save(user("Professor SENAI", "senai.device.rules@matriz.test",
                "REG-SENAI-DEVICE-RULES", Role.SENAI));

        wegToken = tokenOf(weg);
        managementToken = tokenOf(management);
        requesterId = requester.getId();
    }

    // ------------------------------------------------------------------
    // RN-10: removal guarded by active reservations
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 400 with an active APPROVED reservation and 204 after it is CANCELLED")
    void shouldBlockRemovalWhileReservationIsActiveAndAllowItAfterCancellation() throws Exception {

        String firstSerial = "11111";
        String secondSerial = "22222";
        saveAvailableDevices(DeviceCategories.TABLET, firstSerial, secondSerial);
        Reservation reservation = saveDeviceReservation(DeviceCategories.TABLET, 2,
                ZonedDateTime.now(ZONE).minusHours(1),
                ZonedDateTime.now(ZONE).plusHours(2));

        String url = deleteUrl("TABLET", firstSerial, secondSerial);

        perform(delete(url), managementToken, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição inválida!"));

        assertTrue(deviceRepository.existsDeviceBySerialNumber(firstSerial));
        assertTrue(deviceRepository.existsDeviceBySerialNumber(secondSerial));

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservationRepository.saveAndFlush(reservation);

        perform(delete(url), managementToken, null)
                .andExpect(status().isNoContent());

        assertFalse(deviceRepository.existsDeviceBySerialNumber(firstSerial));
        assertFalse(deviceRepository.existsDeviceBySerialNumber(secondSerial));
    }

    // ------------------------------------------------------------------
    // RN-11: category not allowed by the profile
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 403 when WEG tries to register or remove TABLET devices")
    void shouldForbidWegManagingTablets() throws Exception {

        perform(post(ENDPOINT), wegToken, body("TABLET", null, "51001"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"));

        perform(delete(deleteUrl("TABLET", "51002", "51003")), wegToken, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        assertFalse(deviceRepository.existsDeviceBySerialNumber("51001"));
    }

    @Test
    @DisplayName("Should answer 403 when MANAGEMENT tries to register or remove NOTEBOOK devices")
    void shouldForbidManagementManagingNotebooks() throws Exception {

        perform(post(ENDPOINT), managementToken, body("NOTEBOOK", null, "51004"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"));

        perform(delete(deleteUrl("NOTEBOOK", "51005", "51006")), managementToken, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        assertFalse(deviceRepository.existsDeviceBySerialNumber("51004"));
    }

    @Test
    @DisplayName("Should answer 403 when PATCH targets a device of a category forbidden to the profile")
    void shouldForbidAvailabilityChangeOfForbiddenActualCategory() throws Exception {

        String tabletSerial = "51007";
        String notebookSerial = "51008";
        saveAvailableDevices(DeviceCategories.TABLET, tabletSerial);
        saveAvailableDevices(DeviceCategories.NOTEBOOK, notebookSerial);

        // WEG cannot change a TABLET, even when the request says NOTEBOOK
        perform(patch(ENDPOINT), wegToken, availabilityBody(null, tabletSerial))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // MANAGEMENT cannot change a NOTEBOOK, even when the request says TABLET
        perform(patch(ENDPOINT), managementToken, availabilityBody(null, notebookSerial))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        assertEquals(DeviceAvailability.AVAILABLE, findDevice(tabletSerial).getDeviceAvailability());
        assertEquals(DeviceAvailability.AVAILABLE, findDevice(notebookSerial).getDeviceAvailability());
    }

    // ------------------------------------------------------------------
    // RN-12: explicit available flag
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should keep an AVAILABLE device available when PATCH explicitly sends available true")
    void shouldKeepAvailableDeviceAvailableWhenFlagIsTrue() throws Exception {

        String serial = "30001";
        saveAvailableDevices(DeviceCategories.TABLET, serial);

        perform(patch(ENDPOINT), managementToken, availabilityBody(true, serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true))
                .andExpect(jsonPath("$[0].serialNumber").value(serial));

        assertEquals(DeviceAvailability.AVAILABLE, findDevice(serial).getDeviceAvailability());
    }

    @Test
    @DisplayName("Should keep an UNAVAILABLE device unavailable when PATCH explicitly sends available false")
    void shouldKeepUnavailableDeviceUnavailableWhenFlagIsFalse() throws Exception {

        String serial = "30002";
        saveDevice(DeviceCategories.NOTEBOOK, serial, DeviceAvailability.UNAVAILABLE);

        perform(patch(ENDPOINT), wegToken, availabilityBody(false, serial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(false));

        assertEquals(DeviceAvailability.UNAVAILABLE, findDevice(serial).getDeviceAvailability());
    }

    @Test
    @DisplayName("Should toggle availability when the PATCH request omits the available flag")
    void shouldToggleAvailabilityWhenFlagIsOmitted() throws Exception {

        String tabletSerial = "30003";
        String headphoneSerial = "30004";
        saveAvailableDevices(DeviceCategories.TABLET, tabletSerial);
        saveAvailableDevices(DeviceCategories.HEADPHONE, headphoneSerial);

        perform(patch(ENDPOINT), managementToken, availabilityBody(null, tabletSerial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(false));

        perform(patch(ENDPOINT), wegToken, availabilityBody(null, headphoneSerial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(false));

        assertEquals(DeviceAvailability.UNAVAILABLE, findDevice(tabletSerial).getDeviceAvailability());
        assertEquals(DeviceAvailability.UNAVAILABLE, findDevice(headphoneSerial).getDeviceAvailability());
    }

    @Test
    @DisplayName("Should authorize PATCH against the actual device category, not the requested one")
    void shouldAuthorizePatchAgainstActualDeviceCategory() throws Exception {

        String tabletSerial = "30005";
        String notebookSerial = "30006";
        saveAvailableDevices(DeviceCategories.TABLET, tabletSerial);
        saveAvailableDevices(DeviceCategories.NOTEBOOK, notebookSerial);

        perform(patch(ENDPOINT), managementToken, availabilityBody(null, tabletSerial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].deviceCategory").value("TABLET"))
                .andExpect(jsonPath("$[0].available").value(false));

        perform(patch(ENDPOINT), wegToken, availabilityBody(null, notebookSerial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].deviceCategory").value("NOTEBOOK"))
                .andExpect(jsonPath("$[0].available").value(false));

        assertEquals(DeviceAvailability.UNAVAILABLE, findDevice(tabletSerial).getDeviceAvailability());
        assertEquals(DeviceAvailability.UNAVAILABLE, findDevice(notebookSerial).getDeviceAvailability());
    }

    // ------------------------------------------------------------------
    // RN-13: serial number validation
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Should answer 400 when a serial number does not contain exactly five digits")
    void shouldRejectSerialNumbersWithoutFiveDigits() throws Exception {

        perform(post(ENDPOINT), managementToken, body("TABLET", null, "1234"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição inválida!"));

        perform(post(ENDPOINT), managementToken, body("TABLET", null, "abcde"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        perform(post(ENDPOINT), managementToken, body("TABLET", null, "123456"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertFalse(deviceRepository.existsDeviceBySerialNumber("1234"));
        assertFalse(deviceRepository.existsDeviceBySerialNumber("abcde"));
        assertFalse(deviceRepository.existsDeviceBySerialNumber("123456"));
    }

    @Test
    @DisplayName("Should answer 409 when the same serial number appears twice in one create request")
    void shouldRejectDuplicatedSerialNumbersInSameRequest() throws Exception {

        perform(post(ENDPOINT), managementToken, body("TABLET", null, "40001", "40001"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito!"));

        assertFalse(deviceRepository.existsDeviceBySerialNumber("40001"));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ResultActions perform(MockHttpServletRequestBuilder request,
                                  String bearerToken, String json) throws Exception {
        MockHttpServletRequestBuilder authenticated = request
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken);

        if (json != null) {
            authenticated.contentType(MediaType.APPLICATION_JSON).content(json);
        }

        return mockMvc.perform(authenticated);
    }

    private String body(String category, Boolean available, String... serialNumbers) {
        String availableField = available == null ? "" : ", \"available\": " + available;

        return """
                {
                  "deviceCategory": "%s",
                  "serialNumbers": [%s]%s
                }
                """.formatted(category, serialsJson(serialNumbers), availableField);
    }

    private String availabilityBody(Boolean available, String... serialNumbers) {
        String availableField = available == null ? "" : ", \"available\": " + available;

        return """
                {
                  "serialNumbers": [%s]%s
                }
                """.formatted(serialsJson(serialNumbers), availableField);
    }

    private String serialsJson(String... serialNumbers) {
        StringBuilder serialsJson = new StringBuilder();
        for (int i = 0; i < serialNumbers.length; i++) {
            if (i > 0) {
                serialsJson.append(", ");
            }
            serialsJson.append('"').append(serialNumbers[i]).append('"');
        }
        return serialsJson.toString();
    }

    private String deleteUrl(String category, String... serialNumbers) {
        return ENDPOINT + "?deviceCategory=" + category + "&serialNumbers=" + String.join(",", serialNumbers);
    }

    private void saveAvailableDevices(DeviceCategories category, String... serialNumbers) {
        for (String serialNumber : serialNumbers) {
            saveDevice(category, serialNumber, DeviceAvailability.AVAILABLE);
        }
    }

    private Device saveDevice(DeviceCategories category, String serialNumber, DeviceAvailability availability) {
        return deviceRepository.save(Device.builder()
                .deviceCategories(category)
                .serialNumber(serialNumber)
                .deviceAvailability(availability)
                .build());
    }

    private Device findDevice(String serialNumber) {
        return deviceRepository.findAllBySerialNumberIn(List.of(serialNumber)).get(0);
    }

    private Reservation saveDeviceReservation(DeviceCategories category, int quantity,
                                              ZonedDateTime startAt, ZonedDateTime endAt) {
        return reservationRepository.save(Reservation.builder()
                .requesterId(requesterId)
                .deviceCategory(category.name())
                .status(ReservationStatus.APPROVED)
                .quantity(quantity)
                .startAt(startAt)
                .endAt(endAt)
                .purpose("Reserva existente de tablets")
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
