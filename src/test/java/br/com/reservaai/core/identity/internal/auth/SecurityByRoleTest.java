package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.enums.Role;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Integration tests of the access matrix of {@code SecurityConfiguration}.
 * <p>
 * For each route it checks every role: a role that is allowed must NOT be answered with 401/403
 * (the request reaches the controller, which may answer 200, 204, 400 or 404 for the dummy data),
 * and a role that is not allowed must be answered with 403. Requests without a token must get 401.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityByRoleTest {

    private static final Set<Role> ALL = EnumSet.allOf(Role.class);
    private static final Set<Role> ADMIN_ONLY = EnumSet.of(Role.ADMIN);
    private static final Set<Role> WEG_ONLY = EnumSet.of(Role.WEG);
    private static final Set<Role> WEG_AND_MANAGEMENT = EnumSet.of(Role.WEG, Role.MANAGEMENT);
    private static final Set<Role> RESERVATION_ROLES = EnumSet.of(Role.WEG, Role.MANAGEMENT, Role.SENAI);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private final Map<Role, String> tokens = new EnumMap<>(Role.class);

    @BeforeEach
    void setUp() {
        int number = 40000;
        for (Role role : Role.values()) {
            User user = userRepository.save(User.builder()
                    .name("Usuário " + role)
                    .email(role.name().toLowerCase() + "@matriz.test")
                    .registration(String.valueOf(number++))
                    .passwordHash("{noop}123456")
                    .role(role)
                    .createdAt(LocalDateTime.now())
                    .build());
            tokens.put(role, jwtTokenService.generateToken(new UserDetailsImpl(user)));
        }
    }

    @Test
    @DisplayName("Users: only ADMIN")
    void usersAreAdminOnly() throws Exception {
        assertMatrix(HttpMethod.GET, "/api/v1/users", ADMIN_ONLY);
        assertMatrix(HttpMethod.DELETE, "/api/v1/users/" + UUID.randomUUID(), ADMIN_ONLY);
    }

    @Test
    @DisplayName("Rooms: listing for WEG, MANAGEMENT and SENAI; changes only for WEG")
    void roomsMatrix() throws Exception {
        assertMatrix(HttpMethod.GET, "/api/v1/rooms", RESERVATION_ROLES);
        assertMatrix(HttpMethod.POST, "/api/v1/rooms/register", WEG_ONLY);
        assertMatrix(HttpMethod.DELETE, "/api/v1/rooms/" + UUID.randomUUID(), WEG_ONLY);
    }

    @Test
    @DisplayName("Devices: WEG and MANAGEMENT")
    void devicesMatrix() throws Exception {
        assertMatrix(HttpMethod.GET, "/api/v1/devices", WEG_AND_MANAGEMENT);
        assertMatrix(HttpMethod.POST, "/api/v1/devices", WEG_AND_MANAGEMENT);
        assertMatrix(HttpMethod.PATCH, "/api/v1/devices", WEG_AND_MANAGEMENT);
        assertMatrix(HttpMethod.DELETE, "/api/v1/devices", WEG_AND_MANAGEMENT);
    }

    @Test
    @DisplayName("Reservations: WEG, MANAGEMENT and SENAI; pending list only WEG and MANAGEMENT")
    void reservationsMatrix() throws Exception {
        assertMatrix(HttpMethod.POST, "/api/v1/reserves", RESERVATION_ROLES);
        assertMatrix(HttpMethod.GET, "/api/v1/reserves/my-reservations", RESERVATION_ROLES);
        assertMatrix(HttpMethod.GET, "/api/v1/reserves/monthly", RESERVATION_ROLES);
        assertMatrix(HttpMethod.DELETE, "/api/v1/reserves/rooms/" + UUID.randomUUID(), RESERVATION_ROLES);
        assertMatrix(HttpMethod.DELETE, "/api/v1/reserves/devices/" + UUID.randomUUID(), RESERVATION_ROLES);
        assertMatrix(HttpMethod.DELETE, "/api/v1/reserves/rooms/" + UUID.randomUUID() + "/approved", WEG_ONLY);
        assertMatrix(HttpMethod.GET, "/api/v1/reserves/pending", WEG_AND_MANAGEMENT);
    }

    @Test
    @DisplayName("Session routes: any authenticated role")
    void sessionRoutesAcceptAnyRole() throws Exception {
        assertMatrix(HttpMethod.GET, "/api/v1/auth/validate", ALL);
    }

    @Test
    @DisplayName("Public routes answer without a token")
    void publicRoutesDoNotRequireToken() throws Exception {
        int login = mockMvc.perform(request(HttpMethod.POST, "/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn().getResponse().getStatus();
        int firstAccess = mockMvc.perform(request(HttpMethod.POST, "/api/v1/auth/first-access")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andReturn().getResponse().getStatus();

        assertTrue(login != 401 && login != 403, "login must be public, got " + login);
        assertTrue(firstAccess != 401 && firstAccess != 403, "first-access must be public, got " + firstAccess);
    }

    /**
     * Calls the route with no token and with the token of every role, collecting every answer
     * that does not match the matrix, and fails once with the complete list.
     */
    private void assertMatrix(HttpMethod method, String path, Set<Role> allowed) throws Exception {
        List<String> problems = new ArrayList<>();

        int withoutToken = call(method, path, null);
        if (withoutToken != 401) {
            problems.add(method + " " + path + " without token: expected 401 but was " + withoutToken);
        }

        for (Role role : Role.values()) {
            int status = call(method, path, tokens.get(role));
            boolean denied = status == 401 || status == 403;

            if (allowed.contains(role) && denied) {
                problems.add(method + " " + path + " as " + role + ": should be allowed but was " + status);
            }
            if (!allowed.contains(role) && status != 403) {
                problems.add(method + " " + path + " as " + role + ": expected 403 but was " + status);
            }
        }

        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private int call(HttpMethod method, String path, String token) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}");
        if (token != null) {
            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        try {
            return mockMvc.perform(builder).andReturn().getResponse().getStatus();
        } catch (jakarta.servlet.ServletException exception) {
            // The request got past security and failed inside the controller: access was allowed.
            return 500;
        }
    }
}
