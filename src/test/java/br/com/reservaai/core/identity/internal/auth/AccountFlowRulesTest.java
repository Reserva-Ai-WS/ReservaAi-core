package br.com.reservaai.core.identity.internal.auth;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.AccountMailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the account rules RN-18 (registration by an ADMIN,
 * provisional login 428, first access and final login 200) and RN-19 (only the
 * owner or an ADMIN may reset a password), exercised through the real API.
 * <p>
 * The provisional password is generated randomly by {@code UserService}, so it
 * is captured from the synchronous call to {@code AccountMailSender}. The whole
 * stack runs against the in-memory database of the "test" profile, and each
 * test rolls back its writes.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccountFlowRulesTest {

    private static final String REGISTER = "/api/v1/users/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String FIRST_ACCESS = "/api/v1/auth/first-access";
    private static final String RESET_PASSWORD = "/api/v1/auth/reset-password";

    private static final String NEW_USER_NAME = "Fluxo Novo";
    private static final String NEW_USER_EMAIL = "fluxo.novo@senai.br";
    private static final String NEW_USER_REGISTRATION = "93001";
    private static final String NEW_PASSWORD = "MinhaNovaSenha1";

    private static final String TARGET_EMAIL = "alvo@weg.net";
    private static final String TARGET_INITIAL_PASSWORD = "SenhaInicial1";
    private static final String RESET_NEW_PASSWORD = "NovaSenha@456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private AccountMailSender accountMail;

    private String adminToken;
    private String nonAdminToken;

    @BeforeEach
    void setUp() {
        User admin = saveUser("Admin Fluxo", "admin.fluxo@senai.br", "94001", Role.ADMIN, "SenhaAdmin1");
        adminToken = tokenOf(admin);

        User nonAdmin = saveUser("Não Admin", "nao.admin@senai.br", "94002", Role.SENAI, "SenhaUsuario1");
        nonAdminToken = tokenOf(nonAdmin);

        saveUser("Usuário Alvo", TARGET_EMAIL, "94003", Role.WEG, TARGET_INITIAL_PASSWORD);
    }

    @Test
    @DisplayName("RN-18: register, provisional login 428, first access and login with the new password 200")
    void fullRegistrationAndFirstAccessFlow() throws Exception {
        register("""
                {"registration":"93001","name":"Fluxo Novo","email":"fluxo.novo@senai.br","role":"SENAI"}
                """).andExpect(status().isCreated());

        String provisionalPassword = capturedProvisionalPassword();

        login(NEW_USER_EMAIL, provisionalPassword).andExpect(status().is(428));

        firstAccess(NEW_USER_EMAIL, provisionalPassword, NEW_PASSWORD).andExpect(status().isOk());

        login(NEW_USER_EMAIL, NEW_PASSWORD).andExpect(status().isOk());
        login(NEW_USER_EMAIL, provisionalPassword).andExpect(status().isUnauthorized());

        User saved = userRepository.findByEmail(NEW_USER_EMAIL).orElseThrow();
        assertFalse(saved.isMustChangePassword());
        assertTrue(passwordEncoder.matches(NEW_PASSWORD, saved.getPasswordHash()));
    }

    @Test
    @DisplayName("RN-18: first access with a wrong provisional password answers 401")
    void firstAccessWithWrongProvisionalPasswordAnswersUnauthorized() throws Exception {
        register("""
                {"registration":"93001","name":"Fluxo Novo","email":"fluxo.novo@senai.br","role":"SENAI"}
                """).andExpect(status().isCreated());

        capturedProvisionalPassword();

        firstAccess(NEW_USER_EMAIL, "errada", NEW_PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        User unchanged = userRepository.findByEmail(NEW_USER_EMAIL).orElseThrow();
        assertTrue(unchanged.isMustChangePassword());
    }

    @Test
    @DisplayName("RN-18: repeating first access with the new password answers 409")
    void repeatedFirstAccessAnswersConflict() throws Exception {
        register("""
                {"registration":"93001","name":"Fluxo Novo","email":"fluxo.novo@senai.br","role":"SENAI"}
                """).andExpect(status().isCreated());

        String provisionalPassword = capturedProvisionalPassword();
        firstAccess(NEW_USER_EMAIL, provisionalPassword, NEW_PASSWORD).andExpect(status().isOk());

        firstAccess(NEW_USER_EMAIL, NEW_PASSWORD, "OutraSenha123")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito!"))
                .andExpect(jsonPath("$.message").value("Esta conta não precisa de troca de senha."));
    }

    @Test
    @DisplayName("RN-19: a non-ADMIN cannot reset another account's password (403)")
    void nonAdminCannotResetAnotherAccount() throws Exception {
        resetPassword(nonAdminToken, """
                {"email":"alvo@weg.net","newPassword":"NovaSenha@456"}
                """)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"))
                .andExpect(jsonPath("$.message").value("Seu perfil não tem permissão para acessar este recurso."));

        User unchanged = userRepository.findByEmail(TARGET_EMAIL).orElseThrow();
        assertTrue(passwordEncoder.matches(TARGET_INITIAL_PASSWORD, unchanged.getPasswordHash()));
    }

    @Test
    @DisplayName("RN-19: an ADMIN can reset another account's password (200)")
    void adminCanResetAnotherAccount() throws Exception {
        resetPassword(adminToken, """
                {"email":"alvo@weg.net","newPassword":"NovaSenha@456"}
                """).andExpect(status().isOk());

        User updated = userRepository.findByEmail(TARGET_EMAIL).orElseThrow();
        assertTrue(passwordEncoder.matches(RESET_NEW_PASSWORD, updated.getPasswordHash()));
    }

    @Test
    @DisplayName("RN-18: login ignores the case of the e-mail")
    void loginIgnoresEmailCase() throws Exception {
        saveUser("João Caixa", "Joao@WEG.net", "95001", Role.WEG, "SenhaJoao1");

        login("joao@weg.net", "SenhaJoao1").andExpect(status().isOk());
    }

    @Test
    @DisplayName("RN-19: password reset finds the account ignoring the case of the e-mail")
    void resetPasswordIgnoresEmailCase() throws Exception {
        saveUser("João Caixa", "Joao@WEG.net", "95001", Role.WEG, "SenhaJoao1");

        resetPassword(adminToken, """
                {"email":"joao@weg.net","newPassword":"NovaSenha@456"}
                """).andExpect(status().isOk());

        User updated = userRepository.findByEmail("joao@weg.net").orElseThrow();
        assertTrue(passwordEncoder.matches(RESET_NEW_PASSWORD, updated.getPasswordHash()));
    }

    private User saveUser(String name, String email, String registration, Role role, String password) {
        return userRepository.save(User.builder()
                .name(name)
                .email(email)
                .registration(registration)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private String tokenOf(User user) {
        return jwtTokenService.generateToken(new UserDetailsImpl(user));
    }

    private String capturedProvisionalPassword() {
        ArgumentCaptor<String> password = ArgumentCaptor.forClass(String.class);
        verify(accountMail).sendAccountCreated(
                eq(NEW_USER_NAME), eq(NEW_USER_EMAIL), eq(NEW_USER_REGISTRATION), password.capture());
        return password.getValue();
    }

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post(REGISTER)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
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

    private ResultActions resetPassword(String token, String body) throws Exception {
        return mockMvc.perform(post(RESET_PASSWORD)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
