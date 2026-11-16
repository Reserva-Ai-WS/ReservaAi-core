package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.dto.FirstAccessDto;
import br.com.reservaai.core.identity.internal.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.AccountMailSender;
import br.com.reservaai.core.shared.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FirstAccessTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AccountMailSender accountMail;

    @Mock
    private JwtTokenService jwtTokenService;

    @InjectMocks
    private AuthService service;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .name("Ana")
                .email("ana@senai.com.br")
                .registration("12345")
                .passwordHash("hash-provisoria")
                .role(Role.SENAI)
                .mustChangePassword(true)
                .build();
    }

    @Test
    @DisplayName("Should save the new password, clear the flag, warn by e-mail and log the user in")
    void shouldChangeProvisionalPassword() {
        when(userRepository.findByEmailOrRegistration("12345", "12345")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Provisoria1", "hash-provisoria")).thenReturn(true);
        when(passwordEncoder.encode("NovaSenha@1")).thenReturn("hash-nova");

        when(jwtTokenService.generateToken(any(UserDetailsImpl.class))).thenReturn("jwt-gerado");

        RecoveryJwtTokenDto result = service.firstAccess(new FirstAccessDto("12345", "Provisoria1", "NovaSenha@1"));

        assertEquals("jwt-gerado", result.token());
        assertEquals(Role.SENAI, result.role());
        assertEquals("hash-nova", user.getPasswordHash());
        assertFalse(user.isMustChangePassword());
        verify(userRepository).save(user);
        verify(accountMail).sendPasswordReset("Ana", "ana@senai.com.br");
    }

    @Test
    @DisplayName("Should answer 401 when the provisional password is wrong")
    void shouldRejectWrongProvisionalPassword() {
        when(userRepository.findByEmailOrRegistration("12345", "12345")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("errada", "hash-provisoria")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> service.firstAccess(new FirstAccessDto("12345", "errada", "NovaSenha@1")));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should answer 401 when the user does not exist")
    void shouldRejectUnknownUser() {
        when(userRepository.findByEmailOrRegistration("99999", "99999")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> service.firstAccess(new FirstAccessDto("99999", "qualquer", "NovaSenha@1")));
    }

    @Test
    @DisplayName("Should answer 409 when the account already has its own password")
    void shouldRejectWhenNoChangeIsRequired() {
        user.setMustChangePassword(false);
        when(userRepository.findByEmailOrRegistration("12345", "12345")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Provisoria1", "hash-provisoria")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.firstAccess(new FirstAccessDto("12345", "Provisoria1", "NovaSenha@1")));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should answer 400 when the new password equals the provisional one")
    void shouldRejectSamePassword() {
        when(userRepository.findByEmailOrRegistration("12345", "12345")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Provisoria1", "hash-provisoria")).thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> service.firstAccess(new FirstAccessDto("12345", "Provisoria1", "Provisoria1")));

        verify(userRepository, never()).save(any(User.class));
    }
}
