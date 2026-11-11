package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests of {@link UserDetailsServiceImpl#loadUserByUsername(String)},
 * used by Spring Security at login (e-mail or registration number).
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserDetailsServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserDetailsServiceImpl service;

    private User user() {
        return User.builder()
                .id(UUID.randomUUID())
                .registration("WEG001")
                .name("Funcionário WEG")
                .email("weg@reservaai.local")
                .passwordHash("hash-da-senha")
                .role(Role.WEG)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Should load the user by e-mail with password hash and role authority")
    void shouldLoadUserByEmail() {

        when(userRepository.findByEmailOrRegistration("weg@reservaai.local", "weg@reservaai.local"))
                .thenReturn(Optional.of(user()));

        UserDetails details = service.loadUserByUsername("weg@reservaai.local");

        assertEquals("weg@reservaai.local", details.getUsername());
        assertEquals("hash-da-senha", details.getPassword());
        assertEquals(1, details.getAuthorities().size());
        assertEquals("ROLE_WEG", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    @DisplayName("Should load the user by registration number")
    void shouldLoadUserByRegistration() {

        when(userRepository.findByEmailOrRegistration("WEG001", "WEG001"))
                .thenReturn(Optional.of(user()));

        UserDetails details = service.loadUserByUsername("WEG001");

        assertEquals("weg@reservaai.local", details.getUsername());
    }

    @Test
    @DisplayName("Should throw exception when the user does not exist")
    void shouldThrowExceptionWhenUserDoesNotExist() {

        when(userRepository.findByEmailOrRegistration("ninguem", "ninguem"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("ninguem")
        );

        assertEquals("Usuário não encontrado.", exception.getMessage());
    }
}
