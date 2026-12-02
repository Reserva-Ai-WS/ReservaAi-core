package br.com.reservaai.core.room.internal.controller;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.enums.RoomAvailability;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the room availability update endpoint (US-30):
 * {@code PATCH /api/v1/rooms/{id}/availability}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomAvailabilityApiTest {

    private static final String ENDPOINT = "/api/v1/rooms/%s/availability";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private String wegToken;
    private String senaiToken;
    private Room room;

    @BeforeEach
    void setUp() {
        User weg = userRepository.save(user("Operador WEG", "weg.room.availability@matriz.test", Role.WEG));
        User senai = userRepository.save(user("Docente SENAI", "senai.room.availability@matriz.test", Role.SENAI));

        wegToken = tokenOf(weg);
        senaiToken = tokenOf(senai);

        room = roomRepository.save(Room.builder()
                .capacity(25)
                .location("Sala " + UUID.randomUUID())
                .build());
    }

    @Test
    @DisplayName("Should update room availability with 200 OK when the payload is valid")
    void shouldAlterAvailabilityToUnavailable() throws Exception {

        performPatch(room.getId(), wegToken, """
                {"availability": "UNAVAILABLE"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(room.getId().toString()))
                .andExpect(jsonPath("$.location").value(room.getLocation()))
                .andExpect(jsonPath("$.availability").value("UNAVAILABLE"));

        Room updated = roomRepository.findById(room.getId()).orElseThrow();
        assertEquals(RoomAvailability.UNAVAILABLE, updated.getAvailability());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when availability is null")
    void shouldRejectNullAvailability() throws Exception {

        performPatch(room.getId(), wegToken, """
                {"availability": null}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("availability: A disponibilidade é obrigatória"));

        Room unchanged = roomRepository.findById(room.getId()).orElseThrow();
        assertEquals(RoomAvailability.AVAILABLE, unchanged.getAvailability());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when availability is missing from the body")
    void shouldRejectMissingAvailability() throws Exception {

        performPatch(room.getId(), wegToken, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("availability: A disponibilidade é obrigatória"));
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when a non-WEG user tries to alter availability")
    void shouldRejectNonWegUser() throws Exception {

        performPatch(room.getId(), senaiToken, """
                {"availability": "UNAVAILABLE"}
                """)
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the room does not exist")
    void shouldReturnNotFoundWhenRoomDoesNotExist() throws Exception {

        performPatch(UUID.randomUUID(), wegToken, """
                {"availability": "UNAVAILABLE"}
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private ResultActions performPatch(UUID id, String token, String json) throws Exception {
        return mockMvc.perform(patch(ENDPOINT.formatted(id))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private User user(String name, String email, Role role) {
        return User.builder()
                .name(name)
                .email(email)
                .registration("REG-" + Math.abs(email.hashCode()))
                .passwordHash("{noop}123456")
                .role(role)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
