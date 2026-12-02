package br.com.reservaai.core.room.internal.controller;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the room registration endpoint (RN-20): {@code POST /api/v1/rooms/register}.
 * <p>
 * The service trims the informed location and compares it case-insensitively, so a room cannot be
 * registered twice at the same place. A successful registration is asserted in the same class to
 * give meaning to the conflict cases.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomRegistrationApiTest {

    private static final String ENDPOINT = "/api/v1/rooms/register";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private String wegToken;

    @BeforeEach
    void setUp() {
        User weg = userRepository.save(User.builder()
                .name("Operador WEG")
                .email("weg.room.registration@matriz.test")
                .registration("REG-WEG-ROOM-REGISTRATION")
                .passwordHash("{noop}123456")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build());

        wegToken = tokenOf(weg);
    }

    @Test
    @DisplayName("Should register a room with 201 Created when the location is new")
    void shouldRegisterRoomWithNewLocation() throws Exception {

        String location = "Sala " + UUID.randomUUID();

        register(body(20, location))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.capacity").value(20))
                .andExpect(jsonPath("$.location").value(location));

        assertTrue(roomRepository.existsByLocationIgnoreCase(location));
    }

    @Test
    @DisplayName("Should answer 409 Conflict when the location is already registered")
    void shouldRejectAlreadyRegisteredLocation() throws Exception {

        String location = "Room " + UUID.randomUUID();
        register(body(20, location))
                .andExpect(status().isCreated());

        register(body(30, location))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito!"))
                .andExpect(jsonPath("$.message").value("Já existe uma sala cadastrada nesse local."));

        assertEquals(1, roomRepository.findAll().stream()
                .filter(room -> room.getLocation().equalsIgnoreCase(location))
                .count());
    }

    @Test
    @DisplayName("Should answer 409 Conflict for an existing location with different casing and surrounding spaces")
    void shouldRejectAlreadyRegisteredLocationWithDifferentCasingAndSpaces() throws Exception {

        String location = "Lab " + UUID.randomUUID();
        register(body(20, location))
                .andExpect(status().isCreated());

        register(body(30, "  " + location.toUpperCase() + "  "))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        register(body(40, " " + location.toLowerCase() + " "))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(1, roomRepository.findAll().stream()
                .filter(room -> room.getLocation().trim().equalsIgnoreCase(location))
                .count());
    }

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post(ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String body(int capacity, String location) {
        return """
                {
                  "capacity": %d,
                  "location": "%s"
                }
                """.formatted(capacity, location);
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
