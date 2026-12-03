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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the user registration rules RN-14 (conflicts) and RN-15
 * (exactly five digits on the registration number), exercised through
 * {@code POST /api/v1/users/register} with an ADMIN token.
 * <p>
 * The whole stack is used (security filter chain, JWT filter, controller,
 * validation, service and JPA repositories) against the in-memory database of
 * the "test" profile. Conflicting users are seeded directly in the repository.
 * </p>
 *
 * @since v1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserRegistrationRulesTest {

    private static final String REGISTER = "/api/v1/users/register";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private String adminToken;

    @BeforeEach
    void setUp() {
        User admin = userRepository.save(User.builder()
                .name("Admin Cadastro")
                .email("admin.cadastro@senai.br")
                .registration("90001")
                .passwordHash("{noop}123456")
                .role(Role.ADMIN)
                .createdAt(LocalDateTime.now())
                .build());
        adminToken = jwtTokenService.generateToken(new UserDetailsImpl(admin));
    }

    @Test
    @DisplayName("RN-14: a free e-mail and registration create the user with 201")
    void registersUserWithValidData() throws Exception {
        register("""
                {"registration":"91001","name":"Colaborador Novo","email":"colaborador.novo@weg.net","role":"WEG"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registration").value("91001"))
                .andExpect(jsonPath("$.name").value("Colaborador Novo"))
                .andExpect(jsonPath("$.email").value("colaborador.novo@weg.net"))
                .andExpect(jsonPath("$.role").value("WEG"));

        assertTrue(userRepository.findByEmail("colaborador.novo@weg.net").isPresent());
    }

    @Test
    @DisplayName("RN-14: a duplicate e-mail with different case answers 409")
    void duplicateEmailIgnoringCaseAnswersConflict() throws Exception {
        userRepository.save(User.builder()
                .name("Usuário Conflitante")
                .email("Conflito@Senai.br")
                .registration("91002")
                .passwordHash("{noop}123456")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        register("""
                {"registration":"91003","name":"Outro Usuário","email":"conflito@senai.br","role":"SENAI"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito!"))
                .andExpect(jsonPath("$.message").value("Já existe um usuário com esse e-mail."));

        assertTrue(userRepository.findAll().stream()
                .noneMatch(user -> "91003".equals(user.getRegistration())));
    }

    @Test
    @DisplayName("RN-14: a duplicate registration answers 409")
    void duplicateRegistrationAnswersConflict() throws Exception {
        userRepository.save(User.builder()
                .name("Usuário Com Matrícula")
                .email("matricula.ocupada@senai.br")
                .registration("91004")
                .passwordHash("{noop}123456")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());

        register("""
                {"registration":"91004","name":"Outro Usuário","email":"matricula.nova@senai.br","role":"SENAI"}
                """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito!"))
                .andExpect(jsonPath("$.message").value("Já existe um usuário com essa matrícula."));

        assertTrue(userRepository.findByEmail("matricula.nova@senai.br").isEmpty());
    }

    @Test
    @DisplayName("RN-15: a registration with fewer or more than five digits answers 400")
    void registrationWithoutFiveDigitsAnswersBadRequest() throws Exception {
        register("""
                {"registration":"1234","name":"Matrícula Curta","email":"curta@senai.br","role":"SENAI"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição inválida!"))
                .andExpect(jsonPath("$.message")
                        .value(containsString("A matrícula deve ter exatamente 5 números")));

        register("""
                {"registration":"123456","name":"Matrícula Longa","email":"longa@senai.br","role":"SENAI"}
                """)
                .andExpect(status().isBadRequest());

        assertTrue(userRepository.findByEmail("curta@senai.br").isEmpty());
        assertTrue(userRepository.findByEmail("longa@senai.br").isEmpty());
    }

    @Test
    @DisplayName("RN-15: exactly five digits is accepted at the boundary")
    void exactlyFiveDigitsIsAccepted() throws Exception {
        register("""
                {"registration":"12345","name":"Matrícula Válida","email":"valida@senai.br","role":"SENAI"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registration").value("12345"));

        assertTrue(userRepository.findByEmail("valida@senai.br").isPresent());
    }

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post(REGISTER)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
