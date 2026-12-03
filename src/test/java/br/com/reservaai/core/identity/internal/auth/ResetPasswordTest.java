package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the password reset endpoint:
 * {@code POST /api/v1/auth/reset-password}.
 * <p>
 * They run the whole stack (security filter chain, JWT filter, controller,
 * service and JPA repositories) against the in-memory database of the "test" profile.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ResetPasswordTest {

    private static final String ENDPOINT = "/api/v1/auth/reset-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User user;
    private String token;
    private String userToken;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
                .name("Ana Docente")
                .email("ana@senai.com.br")
                .registration("REG-ANA")
                .passwordHash(passwordEncoder.encode("senhaAntiga123"))
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        User admin = userRepository.save(User.builder()
                .name("Administrador")
                .email("admin@senai.com.br")
                .registration("REG-ADM")
                .passwordHash(passwordEncoder.encode("senhaAdmin123"))
                .role(Role.ADMIN)
                .createdAt(LocalDateTime.now())
                .build());

        token = tokenOf(admin);
        userToken = tokenOf(user);
    }

    @Test
    @DisplayName("Should let an administrator reset the password with 200 OK and encode it with BCrypt")
    void shouldResetPassword() throws Exception {
        String oldPasswordHash = user.getPasswordHash();

        reset("""
                {"email": "ana@senai.com.br", "newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isOk());

        User updated = userRepository.findByEmail("ana@senai.com.br").orElseThrow();

        assertNotEquals(oldPasswordHash, updated.getPasswordHash());
        assertTrue(passwordEncoder.matches("novaSenha@456", updated.getPasswordHash()));
        assertTrue(passwordEncoder.matches("senhaAntiga123", oldPasswordHash));
        assertNotNull(updated.getPasswordChangedAt());
    }

    @Test
    @DisplayName("Should answer 403 Forbidden when a non-administrator tries to reset the own password")
    void shouldForbidNonAdministrator() throws Exception {

        reset(userToken, """
                {"email": "ana@senai.com.br", "newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"));

        User unchanged = userRepository.findByEmail("ana@senai.com.br").orElseThrow();
        assertEquals(user.getPasswordHash(), unchanged.getPasswordHash());
    }

    @Test
    @DisplayName("Should refuse a token issued before the last password change with 401 Unauthorized")
    void shouldRefuseTokenIssuedBeforePasswordChange() throws Exception {

        user.setPasswordChangedAt(Instant.now().plusSeconds(60));
        userRepository.saveAndFlush(user);

        reset(userToken, """
                {"email": "ana@senai.com.br", "newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Sua senha foi alterada. Faça login novamente."));
    }

    @Test
    @DisplayName("Should answer 404 Not Found when the email is not registered")
    void shouldRejectUnregisteredEmail() throws Exception {

        reset("""
                {"email": "inexistente@senai.com.br", "newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Recurso não encontrado!"))
                .andExpect(jsonPath("$.message").value("Nenhum usuário encontrado com o e-mail informado!"))
                .andExpect(jsonPath("$.path").value(ENDPOINT));
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the email is missing")
    void shouldRejectMissingEmail() throws Exception {

        reset("""
                {"newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição inválida!"));
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the email is invalid")
    void shouldRejectInvalidEmail() throws Exception {

        reset("""
                {"email": "email-invalido", "newPassword": "novaSenha@456"}
                """)
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the new password is too short")
    void shouldRejectShortPassword() throws Exception {

        reset("""
                {"email": "ana@senai.com.br", "newPassword": "123"}
                """)
                .andExpect(status().isBadRequest());

        User unchanged = userRepository.findByEmail("ana@senai.com.br").orElseThrow();
        assertEquals(user.getPasswordHash(), unchanged.getPasswordHash());
    }

    @Test
    @DisplayName("Should answer 400 Bad Request when the new password is missing")
    void shouldRejectMissingPassword() throws Exception {

        reset("""
                {"email": "ana@senai.com.br"}
                """)
                .andExpect(status().isBadRequest());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private ResultActions reset(String json) throws Exception {
        return reset(token, json);
    }

    private ResultActions reset(String bearerToken, String json) throws Exception {
        return mockMvc.perform(post(ENDPOINT)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }
}
