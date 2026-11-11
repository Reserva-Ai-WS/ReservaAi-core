package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the lookup methods that {@link UserService} exposes to other modules
 * through {@code UserApi}: {@code findByEmailOrRegistration}, {@code findIdsByRole}
 * and {@code findByRole}.
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserLookupTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    private User user(UUID id) {
        return User.builder()
                .id(id)
                .registration("SNI001")
                .name("Ana Docente")
                .email("ana@senai.com.br")
                .passwordHash("hash")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should return the user summary when searching by e-mail")
    void shouldFindUserByEmail() {

        UUID id = UUID.randomUUID();

        when(repository.findByEmailOrRegistration("ana@senai.com.br", "ana@senai.com.br"))
                .thenReturn(Optional.of(user(id)));

        Optional<UserSummary> result = service.findByEmailOrRegistration("ana@senai.com.br");

        assertTrue(result.isPresent());
        assertEquals(new UserSummary(id, "Ana Docente", "ana@senai.com.br", Role.SENAI), result.get());
    }

    @Test
    @DisplayName("Should return the user summary when searching by registration")
    void shouldFindUserByRegistration() {

        UUID id = UUID.randomUUID();

        when(repository.findByEmailOrRegistration("SNI001", "SNI001"))
                .thenReturn(Optional.of(user(id)));

        Optional<UserSummary> result = service.findByEmailOrRegistration("SNI001");

        assertTrue(result.isPresent());
        assertEquals(id, result.get().id());
    }

    @Test
    @DisplayName("Should return empty when the user does not exist")
    void shouldReturnEmptyWhenUserDoesNotExist() {

        when(repository.findByEmailOrRegistration("ninguem@senai.com.br", "ninguem@senai.com.br"))
                .thenReturn(Optional.empty());

        assertTrue(service.findByEmailOrRegistration("ninguem@senai.com.br").isEmpty());
    }

    @Test
    @DisplayName("Should return the ids of the users that have the role")
    void shouldFindIdsByRole() {

        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID());

        when(repository.findIdsByRole(Role.SENAI)).thenReturn(ids);

        assertEquals(ids, service.findIdsByRole("SENAI"));

        verify(repository).findIdsByRole(Role.SENAI);
    }

    @Test
    @DisplayName("Should return an empty list when no user has the role")
    void shouldReturnEmptyListWhenNoUserHasTheRole() {

        when(repository.findIdsByRole(Role.ADMIN)).thenReturn(List.of());

        assertTrue(service.findIdsByRole("ADMIN").isEmpty());
    }

    @Test
    @DisplayName("Should throw exception when the role name is invalid")
    void shouldThrowExceptionWhenRoleNameIsInvalid() {

        assertThrows(IllegalArgumentException.class, () -> service.findIdsByRole("DIRETOR"));

        verify(repository, never()).findIdsByRole(any(Role.class));
    }

    @Test
    @DisplayName("Should return the role name of the user")
    void shouldFindRoleByUsername() {

        when(repository.findRoleByEmailOrRegistration("weg@weg.net")).thenReturn(Optional.of(Role.WEG));

        assertEquals("WEG", service.findByRole("weg@weg.net"));
    }

    @Test
    @DisplayName("Should throw exception when the user of the role search does not exist")
    void shouldThrowExceptionWhenUserOfTheRoleSearchDoesNotExist() {

        when(repository.findRoleByEmailOrRegistration("ninguem")).thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.findByRole("ninguem")
        );

        assertEquals("Nome de usuário não encontrado!", exception.getMessage());
    }
}
