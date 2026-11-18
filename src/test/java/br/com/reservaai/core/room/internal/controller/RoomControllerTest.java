package br.com.reservaai.core.room.internal.controller;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.room.internal.entity.Room;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RoomControllerTest {

    private static final String BASE_ENDPOINT = "/api/v1/rooms";
    private static final String REGISTER_ENDPOINT = "/api/v1/rooms/register";
    private static final String ROOM_ID_ENDPOINT = "/api/v1/rooms/%s";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User wegUser;
    private User senaiUser;
    private String wegToken;
    private String senaiToken;

    @BeforeEach
    void setUp() {
        wegUser = userRepository.save(User.builder()
                .name("WEG Staff")
                .email("weg.staff@weg.net")
                .registration("88801")
                .passwordHash("{noop}secret")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build());

        senaiUser = userRepository.save(User.builder()
                .name("SENAI Staff")
                .email("senai.staff@senai.br")
                .registration("88802")
                .passwordHash("{noop}secret")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        wegToken = tokenOf(wegUser);
        senaiToken = tokenOf(senaiUser);
    }

    @Test
    @DisplayName("Should register room with 201 Created and return Location header when authenticated as WEG")
    void shouldRegisterRoomSuccessfully() throws Exception {
        String payload = """
                {
                    "capacity": 40,
                    "location": "Bloco B - Sala 204"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.capacity").value(40))
                .andExpect(jsonPath("$.location").value("Bloco B - Sala 204"));

        assertThat(roomRepository.existsByLocationIgnoreCase("Bloco B - Sala 204")).isTrue();
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when room payload has invalid or missing data")
    void shouldRejectInvalidRoomPayload() throws Exception {
        String invalidPayload = """
                {
                    "capacity": 0,
                    "location": ""
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when attempting to register room without token")
    void shouldRejectRoomRegistrationWithoutToken() throws Exception {
        String payload = """
                {
                    "capacity": 20,
                    "location": "Bloco C - Sala 101"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when non-WEG role attempts to register room")
    void shouldRejectRoomRegistrationForNonWegRole() throws Exception {
        String payload = """
                {
                    "capacity": 20,
                    "location": "Bloco C - Sala 102"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senaiToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should list all rooms with 200 OK when authenticated")
    void shouldListRoomsSuccessfully() throws Exception {
        int initialCount = roomRepository.findAll().size();
        roomRepository.save(Room.builder().capacity(15).location("Lab 1").build());
        roomRepository.save(Room.builder().capacity(25).location("Lab 2").build());

        mockMvc.perform(get(BASE_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senaiToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(initialCount + 2));
    }

    @Test
    @DisplayName("Should remove room with 204 No Content when authenticated as WEG")
    void shouldRemoveRoomSuccessfully() throws Exception {
        Room room = roomRepository.save(Room.builder().capacity(30).location("Auditório").build());

        mockMvc.perform(delete(ROOM_ID_ENDPOINT.formatted(room.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isNoContent());

        assertThat(roomRepository.findById(room.getId())).isEmpty();
    }

    @Test
    @DisplayName("Should answer 404 Not Found when removing room that does not exist")
    void shouldAnswerNotFoundWhenRemovingInexistentRoom() throws Exception {
        UUID nonExistentId = UUID.randomUUID();

        mockMvc.perform(delete(ROOM_ID_ENDPOINT.formatted(nonExistentId))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when non-WEG role attempts to delete room")
    void shouldRejectRoomDeletionForNonWegRole() throws Exception {
        Room room = roomRepository.save(Room.builder().capacity(30).location("Auditório").build());

        mockMvc.perform(delete(ROOM_ID_ENDPOINT.formatted(room.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + senaiToken))
                .andExpect(status().isForbidden());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
