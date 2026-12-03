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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the session life cycle: {@code GET /api/v1/auth/validate}
 * and {@code POST /api/v1/auth/logout} (the logout must revoke the token).
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SessionInvalidationTest {

    private static final String VALIDATE = "/api/v1/auth/validate";
    private static final String LOGOUT = "/api/v1/auth/logout";
    private static final String PROTECTED = "/api/v1/reserves/my-reservations";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User user;
    private String token;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
                .name("Ana Docente")
                .email("ana.sessao@senai.com.br")
                .registration("50001")
                .passwordHash("{noop}123456")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        token = newToken();
    }

    @Test
    @DisplayName("validate: 204 while the token is valid")
    void validateAcceptsValidToken() throws Exception {
        validate(token).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("validate: 401 without token")
    void validateRejectsMissingToken() throws Exception {
        mockMvc.perform(get(VALIDATE)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("validate: 401 with a malformed token")
    void validateRejectsMalformedToken() throws Exception {
        validate("isto-nao-e-um-jwt").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("validate: 401 with a token signed by someone else")
    void validateRejectsTamperedToken() throws Exception {
        String tampered = token.substring(0, token.length() - 3)
                + (token.endsWith("aaa") ? "bbb" : "aaa");

        validate(tampered).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("logout: 204 with a valid token")
    void logoutAcceptsValidToken() throws Exception {
        logout(token).andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("logout: 401 without token")
    void logoutRequiresToken() throws Exception {
        mockMvc.perform(post(LOGOUT)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("After logout the same token is refused by validate")
    void tokenIsRevokedForValidate() throws Exception {
        validate(token).andExpect(status().isNoContent());

        logout(token).andExpect(status().isNoContent());

        validate(token).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("After logout the same token is refused by protected routes")
    void tokenIsRevokedForProtectedRoutes() throws Exception {
        mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        logout(token).andExpect(status().isNoContent());

        mockMvc.perform(get(PROTECTED).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("A second logout with the revoked token is refused")
    void secondLogoutIsRefused() throws Exception {
        logout(token).andExpect(status().isNoContent());

        logout(token).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Logging out one session does not revoke another token of the same user")
    void otherSessionsStayValid() throws Exception {
        String otherSession = newToken();

        logout(token).andExpect(status().isNoContent());

        validate(otherSession).andExpect(status().isNoContent());
    }

    private String newToken() {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private ResultActions validate(String bearer) throws Exception {
        return mockMvc.perform(get(VALIDATE).header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer));
    }

    private ResultActions logout(String bearer) throws Exception {
        return mockMvc.perform(post(LOGOUT).header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer));
    }
}
