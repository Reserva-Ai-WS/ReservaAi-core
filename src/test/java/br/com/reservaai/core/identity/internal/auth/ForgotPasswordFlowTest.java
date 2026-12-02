package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.identity.internal.auth.service.PasswordResetLimiter;
import br.com.reservaai.core.shared.AccountMailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of "forgot my password": e-mail -> 6-digit code -> new password.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ForgotPasswordFlowTest {

    private static final String FORGOT = "/api/v1/auth/forgot-password";
    private static final String VERIFY = "/api/v1/auth/forgot-password/verify";
    private static final String RESET = "/api/v1/auth/forgot-password/reset";
    private static final String LOGIN = "/api/v1/auth/login";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private PasswordResetLimiter passwordResetLimiter;

    @MockitoBean
    private AccountMailSender mail;

    @BeforeEach
    void setUp() {
        // The limiter lives in memory for the whole Spring context, so reset it between tests.
        passwordResetLimiter.clear();
        userRepository.save(User.builder()
                .name("Maria Esquecida")
                .email("maria@senai.com.br")
                .registration("70001")
                .passwordHash(passwordEncoder.encode("SenhaAntiga1"))
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private String requestCode(String username) throws Exception {
        json(FORGOT, "{\"username\":\"" + username + "\"}").andExpect(status().isOk());
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mail).sendPasswordResetCode(eq("Maria Esquecida"), eq("maria@senai.com.br"), code.capture());
        return code.getValue();
    }

    private ResultActions json(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    @DisplayName("Full flow by e-mail: code is mailed, verified, and the new password works")
    void fullFlow() throws Exception {
        String code = requestCode("maria@senai.com.br");
        assertTrue(code.matches("\\d{6}"));

        json(VERIFY, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + code + "\"}").andExpect(status().isOk());
        json(RESET, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + code
                + "\",\"newPassword\":\"SenhaNova123\"}").andExpect(status().isOk());

        json(LOGIN, "{\"username\":\"maria@senai.com.br\",\"password\":\"SenhaNova123\"}").andExpect(status().isOk());
        json(LOGIN, "{\"username\":\"maria@senai.com.br\",\"password\":\"SenhaAntiga1\"}").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Registration also identifies the account")
    void byRegistration() throws Exception {
        requestCode("70001");
    }

    @Test
    @DisplayName("Unknown account answers 200 and sends nothing")
    void unknownAccountDoesNotLeak() throws Exception {
        json(FORGOT, "{\"username\":\"ninguem@senai.com.br\"}").andExpect(status().isOk());
        verify(mail, never()).sendPasswordResetCode(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Wrong code is 400 and the password does not change")
    void wrongCode() throws Exception {
        String code = requestCode("maria@senai.com.br");
        String other = code.equals("000000") ? "111111" : "000000";

        json(VERIFY, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + other + "\"}").andExpect(status().isBadRequest());
        json(RESET, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + other
                + "\",\"newPassword\":\"SenhaNova123\"}").andExpect(status().isBadRequest());
        json(LOGIN, "{\"username\":\"maria@senai.com.br\",\"password\":\"SenhaAntiga1\"}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Five wrong attempts invalidate the code, even the right one afterwards")
    void bruteForceInvalidatesCode() throws Exception {
        String code = requestCode("maria@senai.com.br");
        String other = code.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            json(VERIFY, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + other + "\"}").andExpect(status().isBadRequest());
        }
        json(VERIFY, "{\"username\":\"maria@senai.com.br\",\"code\":\"" + code + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A code can be used only once")
    void codeIsSingleUse() throws Exception {
        String code = requestCode("maria@senai.com.br");
        String body = "{\"username\":\"maria@senai.com.br\",\"code\":\"" + code + "\",\"newPassword\":\"SenhaNova123\"}";
        json(RESET, body).andExpect(status().isOk());
        json(RESET, body).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Too many code requests are 429 and stop sending e-mails")
    void requestsAreRateLimited() throws Exception {
        for (int i = 0; i < 3; i++) {
            json(FORGOT, "{\"username\":\"maria@senai.com.br\"}").andExpect(status().isOk());
        }

        json(FORGOT, "{\"username\":\"maria@senai.com.br\"}")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        verify(mail, times(3)).sendPasswordResetCode(eq("Maria Esquecida"), eq("maria@senai.com.br"), anyString());
    }

    @Test
    @DisplayName("Invalid payloads are 400")
    void validation() throws Exception {
        json(FORGOT, "{\"username\":\"\"}").andExpect(status().isBadRequest());
        json(VERIFY, "{\"username\":\"maria@senai.com.br\",\"code\":\"12\"}").andExpect(status().isBadRequest());
        json(RESET, "{\"username\":\"maria@senai.com.br\",\"code\":\"123456\",\"newPassword\":\"123\"}").andExpect(status().isBadRequest());
    }
}
