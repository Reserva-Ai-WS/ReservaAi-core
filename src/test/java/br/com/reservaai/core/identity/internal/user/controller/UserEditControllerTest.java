package br.com.reservaai.core.identity.internal.user.controller;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserEditControllerTest {

    private static final String ENDPOINT = "/api/v1/users/%s";

    private static final String UPDATE_BODY = """
            {
                "registration": "54321",
                "name": "Maria Silva Atualizada",
                "email": "maria.atualizada@weg.net",
                "role": "WEG"
            }
            """;

    private static final String INVALID_BODY = """
            {
                "registration": "123",
                "name": "",
                "email": "email-invalido",
                "role": null
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private User adminUser;
    private User wegUser;
    private User targetUser;

    private String adminToken;
    private String wegToken;

    @BeforeEach
    void setUp() {
        adminUser = userRepository.save(
                user(
                        "11111",
                        "Admin User",
                        "admin@senai.br",
                        Role.ADMIN
                )
        );

        wegUser = userRepository.save(
                user(
                        "22222",
                        "WEG Employee",
                        "weg@weg.net",
                        Role.WEG
                )
        );

        targetUser = userRepository.save(
                user(
                        "33333",
                        "Usuário Original",
                        "original@senai.br",
                        Role.SENAI
                )
        );

        adminToken = tokenOf(adminUser);
        wegToken = tokenOf(wegUser);
    }

    @Test
    void shouldAlterUserDataSuccessfully() throws Exception {
        // Act
        mockMvc.perform(
                        patch(ENDPOINT.formatted(targetUser.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registration").value("54321"))
                .andExpect(jsonPath("$.name").value("Maria Silva Atualizada"))
                .andExpect(jsonPath("$.email").value("maria.atualizada@weg.net"))
                .andExpect(jsonPath("$.role").value("WEG"));

        // Assert - persisted state
        User updatedUser = userRepository.findById(targetUser.getId())
                .orElseThrow();

        assertThat(updatedUser.getRegistration())
                .isEqualTo("54321");
        assertThat(updatedUser.getName())
                .isEqualTo("Maria Silva Atualizada");
        assertThat(updatedUser.getEmail())
                .isEqualTo("maria.atualizada@weg.net");
        assertThat(updatedUser.getRole())
                .isEqualTo(Role.WEG);
    }

    @Test
    void shouldReturnForbiddenWhenAdminEditsOwnAccount() throws Exception {
        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(adminUser.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Acesso negado!"))
                .andExpect(jsonPath("$.message").value("Você não pode editar a própria conta."));

        // The admin must keep their role and data
        User unchangedUser = userRepository.findById(adminUser.getId())
                .orElseThrow();

        assertThat(unchangedUser.getRole()).isEqualTo(Role.ADMIN);
        assertThat(unchangedUser.getEmail()).isEqualTo("admin@senai.br");
    }

    @Test
    void shouldReturnUnauthorizedWhenNoTokenIsProvided() throws Exception {
        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(targetUser.getId()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isUnauthorized());

        // User must remain unchanged
        User unchangedUser = userRepository.findById(targetUser.getId())
                .orElseThrow();

        assertThat(unchangedUser.getRegistration()).isEqualTo("33333");
        assertThat(unchangedUser.getName()).isEqualTo("Usuário Original");
        assertThat(unchangedUser.getEmail()).isEqualTo("original@senai.br");
        assertThat(unchangedUser.getRole()).isEqualTo(Role.SENAI);
    }

    @Test
    void shouldReturnUnauthorizedWhenTokenIsInvalid() throws Exception {
        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(targetUser.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer invalid-token"
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isUnauthorized());

        // User must remain unchanged
        User unchangedUser = userRepository.findById(targetUser.getId())
                .orElseThrow();

        assertThat(unchangedUser.getRegistration()).isEqualTo("33333");
        assertThat(unchangedUser.getEmail()).isEqualTo("original@senai.br");
        assertThat(unchangedUser.getRole()).isEqualTo(Role.SENAI);
    }

    @Test
    void shouldReturnForbiddenWhenNonAdminAttemptsToAlterUser() throws Exception {
        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(targetUser.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + wegToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isForbidden());

        // User must remain unchanged
        User unchangedUser = userRepository.findById(targetUser.getId())
                .orElseThrow();

        assertThat(unchangedUser.getRegistration()).isEqualTo("33333");
        assertThat(unchangedUser.getName()).isEqualTo("Usuário Original");
        assertThat(unchangedUser.getEmail()).isEqualTo("original@senai.br");
        assertThat(unchangedUser.getRole()).isEqualTo(Role.SENAI);
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();

        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(nonExistentId))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(UPDATE_BODY)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error")
                        .value("Recurso não encontrado!"));
    }

    @Test
    void shouldReturnBadRequestWhenPayloadIsInvalid() throws Exception {
        // Act & Assert
        mockMvc.perform(
                        patch(ENDPOINT.formatted(targetUser.getId()))
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + adminToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(INVALID_BODY)
                )
                .andExpect(status().isBadRequest());

        // User must remain unchanged
        User unchangedUser = userRepository.findById(targetUser.getId())
                .orElseThrow();

        assertThat(unchangedUser.getRegistration()).isEqualTo("33333");
        assertThat(unchangedUser.getName()).isEqualTo("Usuário Original");
        assertThat(unchangedUser.getEmail()).isEqualTo("original@senai.br");
    }

    private String tokenOf(User user) {
        UserDetailsImpl userDetails = new UserDetailsImpl(user);
        return jwtTokenService.generateToken(userDetails);
    }

    private User user(
            String registration,
            String name,
            String email,
            Role role
    ) {
        User user = new User();
        user.setRegistration(registration);
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash("{noop}123456");
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }
}
