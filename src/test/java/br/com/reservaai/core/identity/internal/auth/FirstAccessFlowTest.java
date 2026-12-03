package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.enums.Role;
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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the first access flow: login with the provisional password answers 428,
 * {@code POST /api/v1/auth/first-access} replaces it and already logs the user in.
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FirstAccessFlowTest {

    private static final String LOGIN = "/api/v1/auth/login";
    private static final String FIRST_ACCESS = "/api/v1/auth/first-access";
    private static final String PROVISIONAL = "Provisoria1";
    private static final String NEW_PASSWORD = "MinhaNovaSenha1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.save(User.builder()
                .name("Novo Usuário")
                .email("novo@senai.com.br")
                .registration("60001")
                .passwordHash(passwordEncoder.encode(PROVISIONAL))
                .role(Role.SENAI)
                .mustChangePassword(true)
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Test
    @DisplayName("Login with the provisional password answers 428 and sets no cookie")
    void loginAsksForPasswordChange() throws Exception {
        MockHttpServletResponse response = login("novo@senai.com.br", PROVISIONAL)
                .andExpect(status().is(428))
                .andReturn().getResponse();

        assertTrue(response.getHeaders(HttpHeaders.SET_COOKIE).isEmpty());
    }

    @Test
    @DisplayName("Login with a wrong password still answers 401, not 428")
    void wrongPasswordIsStillUnauthorized() throws Exception {
        login("novo@senai.com.br", "errada").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("First access changes the password and returns the token and role cookies")
    void firstAccessLogsTheUserIn() throws Exception {
        MockHttpServletResponse response = firstAccess("novo@senai.com.br", PROVISIONAL, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse();

        var cookies = response.getHeaders(HttpHeaders.SET_COOKIE);
        assertTrue(cookies.stream().anyMatch(c -> c.startsWith("token=") && !c.startsWith("token=;")));
        assertTrue(cookies.stream().anyMatch(c -> c.startsWith("role=SENAI")));

        User saved = userRepository.findByEmail("novo@senai.com.br").orElseThrow();
        assertFalse(saved.isMustChangePassword());
        assertTrue(passwordEncoder.matches(NEW_PASSWORD, saved.getPasswordHash()));
    }

    @Test
    @DisplayName("First access also accepts the registration number as username")
    void firstAccessAcceptsRegistration() throws Exception {
        firstAccess("60001", PROVISIONAL, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    @DisplayName("After the change the new password logs in and the provisional one no longer works")
    void loginAfterChange() throws Exception {
        firstAccess("novo@senai.com.br", PROVISIONAL, NEW_PASSWORD).andExpect(status().isOk());

        login("novo@senai.com.br", NEW_PASSWORD).andExpect(status().isOk());
        login("novo@senai.com.br", PROVISIONAL).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("First access cannot be repeated with the old provisional password")
    void firstAccessCannotBeRepeated() throws Exception {
        firstAccess("novo@senai.com.br", PROVISIONAL, NEW_PASSWORD).andExpect(status().isOk());

        firstAccess("novo@senai.com.br", PROVISIONAL, "OutraSenha123").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("First access with a wrong provisional password answers 401 and changes nothing")
    void wrongProvisionalPassword() throws Exception {
        firstAccess("novo@senai.com.br", "errada", NEW_PASSWORD).andExpect(status().isUnauthorized());

        User unchanged = userRepository.findByEmail("novo@senai.com.br").orElseThrow();
        assertTrue(unchanged.isMustChangePassword());
        assertTrue(passwordEncoder.matches(PROVISIONAL, unchanged.getPasswordHash()));
    }

    @Test
    @DisplayName("First access with an unknown user answers 401")
    void unknownUser() throws Exception {
        firstAccess("nao-existe@senai.com.br", PROVISIONAL, NEW_PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("First access rejects a new password that is too short or equal to the provisional one")
    void invalidNewPassword() throws Exception {
        firstAccess("novo@senai.com.br", PROVISIONAL, "123").andExpect(status().isBadRequest());
        firstAccess("novo@senai.com.br", PROVISIONAL, PROVISIONAL).andExpect(status().isBadRequest());

        assertEquals(true, userRepository.findByEmail("novo@senai.com.br").orElseThrow().isMustChangePassword());
    }

    @Test
    @DisplayName("First access answers 409 for an account that already has its own password")
    void accountWithoutPendingChange() throws Exception {
        firstAccess("novo@senai.com.br", PROVISIONAL, NEW_PASSWORD).andExpect(status().isOk());

        firstAccess("novo@senai.com.br", NEW_PASSWORD, "TerceiraSenha1").andExpect(status().isConflict());
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post(LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"password\": \"" + password + "\"}"));
    }

    private ResultActions firstAccess(String username, String temporaryPassword, String newPassword) throws Exception {
        return mockMvc.perform(post(FIRST_ACCESS)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"" + username + "\", \"temporaryPassword\": \""
                        + temporaryPassword + "\", \"newPassword\": \"" + newPassword + "\"}"));
    }
}
