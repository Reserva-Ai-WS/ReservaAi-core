package br.com.reservaai.core.devices.internal.controller;

import br.com.reservaai.core.devices.enums.DeviceCategories;
import br.com.reservaai.core.devices.internal.entity.Device;
import br.com.reservaai.core.devices.internal.repository.DeviceRepository;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DeviceControllerTest {

    private static final String ENDPOINT = "/api/v1/devices";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User wegUser;
    private User managementUser;
    private User senaiUser;
    private String wegToken;
    private String managementToken;
    private String senaiToken;

    @BeforeEach
    void setUp() {
        wegUser = userRepository.save(User.builder()
                .name("WEG Dev Manager")
                .email("weg.dev@weg.net")
                .registration("77701")
                .passwordHash("{noop}secret")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build());

        managementUser = userRepository.save(User.builder()
                .name("Gestão Equipamentos")
                .email("gestao@senai.br")
                .registration("77702")
                .passwordHash("{noop}secret")
                .role(Role.MANAGEMENT)
                .createdAt(LocalDateTime.now())
                .build());

        senaiUser = userRepository.save(User.builder()
                .name("Aluno SENAI")
                .email("aluno@senai.br")
                .registration("77703")
                .passwordHash("{noop}secret")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        wegToken = tokenOf(wegUser);
        managementToken = tokenOf(managementUser);
        senaiToken = tokenOf(senaiUser);
    }

    @Test
    @DisplayName("Should create notebook devices with 201 Created when authenticated as WEG")
    void shouldCreateNotebookDevicesSuccessfully() throws Exception {
        String payload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["90001", "90002"]
                }
                """;

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2));

        assertThat(deviceRepository.existsDeviceBySerialNumber("90001")).isTrue();
        assertThat(deviceRepository.existsDeviceBySerialNumber("90002")).isTrue();
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when serial numbers do not meet 5-digit pattern")
    void shouldRejectInvalidDeviceSerialNumbers() throws Exception {
        String invalidPayload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["123", "abcde"]
                }
                """;

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when creating device without token")
    void shouldRejectDeviceCreationWithoutToken() throws Exception {
        String payload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["90003"]
                }
                """;

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when unauthorized role calls device management")
    void shouldRejectDeviceCreationForForbiddenRole() throws Exception {
        String payload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["90004"]
                }
                """;

        mockMvc.perform(post(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senaiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should list all devices with 200 OK when authenticated")
    void shouldListDevicesSuccessfully() throws Exception {
        deviceRepository.save(Device.builder().deviceCategories(DeviceCategories.NOTEBOOK).serialNumber("80001").build());
        deviceRepository.save(Device.builder().deviceCategories(DeviceCategories.TABLET).serialNumber("80002").build());

        mockMvc.perform(get(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").isNumber());
    }

    @Test
    @DisplayName("Should remove devices with 204 No Content when authenticated as WEG for notebooks")
    void shouldRemoveDevicesSuccessfully() throws Exception {
        deviceRepository.save(Device.builder().deviceCategories(DeviceCategories.NOTEBOOK).serialNumber("70001").build());

        String deletePayload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["70001"]
                }
                """;

        mockMvc.perform(delete(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deletePayload))
                .andExpect(status().isNoContent());

        assertThat(deviceRepository.existsDeviceBySerialNumber("70001")).isFalse();
    }

    @Test
    @DisplayName("Should answer 404 Not Found when removing devices that do not exist")
    void shouldAnswerNotFoundWhenRemovingInexistentDevice() throws Exception {
        String deletePayload = """
                {
                    "deviceCategory": "NOTEBOOK",
                    "serialNumbers": ["99999"]
                }
                """;

        mockMvc.perform(delete(ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(deletePayload))
                .andExpect(status().isNotFound());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
