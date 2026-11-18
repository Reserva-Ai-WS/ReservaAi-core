package br.com.reservaai.core.identity.internal.user.controller;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerTest {

    private static final String BASE_ENDPOINT = "/api/v1/users";
    private static final String REGISTER_ENDPOINT = "/api/v1/users/register";
    private static final String SEARCH_ENDPOINT = "/api/v1/users/busca";
    private static final String DELETE_ENDPOINT = "/api/v1/users/%s";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User adminUser;
    private User wegUser;
    private String adminToken;
    private String wegToken;

    @BeforeEach
    void setUp() {
        adminUser = userRepository.save(User.builder()
                .name("Super Admin")
                .email("admin.sys@senai.br")
                .registration("99901")
                .passwordHash("{noop}secret")
                .role(Role.ADMIN)
                .createdAt(LocalDateTime.now())
                .build());

        wegUser = userRepository.save(User.builder()
                .name("Funcionario WEG")
                .email("func.weg@weg.net")
                .registration("99902")
                .passwordHash("{noop}secret")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build());

        adminToken = tokenOf(adminUser);
        wegToken = tokenOf(wegUser);
    }

    @Test
    @DisplayName("Should register a new user with 201 Created when authenticated as ADMIN")
    void shouldRegisterUserSuccessfully() throws Exception {
        String payload = """
                {
                    "registration": "99903",
                    "name": "Novo Docente",
                    "email": "novo.docente@senai.br",
                    "role": "SENAI"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.registration").value("99903"))
                .andExpect(jsonPath("$.name").value("Novo Docente"))
                .andExpect(jsonPath("$.email").value("novo.docente@senai.br"))
                .andExpect(jsonPath("$.role").value("SENAI"));

        assertThat(userRepository.findByEmail("novo.docente@senai.br")).isPresent();
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when registration payload has invalid format")
    void shouldRejectInvalidUserPayload() throws Exception {
        String invalidPayload = """
                {
                    "registration": "123",
                    "name": "",
                    "email": "email-invalido",
                    "role": null
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 401 Unauthorized when registering user without token")
    void shouldRejectUserRegistrationWithoutToken() throws Exception {
        String payload = """
                {
                    "registration": "99904",
                    "name": "Sem Token",
                    "email": "semtoken@senai.br",
                    "role": "SENAI"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when non-admin attempts to register user")
    void shouldRejectUserRegistrationForNonAdmin() throws Exception {
        String payload = """
                {
                    "registration": "99905",
                    "name": "Nao Admin",
                    "email": "naoadmin@senai.br",
                    "role": "SENAI"
                }
                """;

        mockMvc.perform(post(REGISTER_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wegToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should list all users with 200 OK when authenticated as ADMIN")
    void shouldListUsersSuccessfully() throws Exception {
        mockMvc.perform(get(BASE_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").isNumber());
    }

    @Test
    @DisplayName("Should search users with 200 OK when authenticated as ADMIN")
    void shouldSearchUsersSuccessfully() throws Exception {
        mockMvc.perform(get(SEARCH_ENDPOINT)
                        .param("termo", "Super Admin")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].name").value("Super Admin"));
    }

    @Test
    @DisplayName("Should remove user with 204 No Content when authenticated as ADMIN")
    void shouldRemoveUserSuccessfully() throws Exception {
        User target = userRepository.save(User.builder()
                .name("Alvo Remocao")
                .email("alvo@senai.br")
                .registration("99990")
                .passwordHash("{noop}secret")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        mockMvc.perform(delete(DELETE_ENDPOINT.formatted(target.getEmail()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findByEmail("alvo@senai.br")).isEmpty();
    }

    @Test
    @DisplayName("Should answer 404 Not Found when removing an inexistent user")
    void shouldAnswerNotFoundWhenRemovingInexistentUser() throws Exception {
        mockMvc.perform(delete(DELETE_ENDPOINT.formatted("inexistente@senai.br"))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }
}
