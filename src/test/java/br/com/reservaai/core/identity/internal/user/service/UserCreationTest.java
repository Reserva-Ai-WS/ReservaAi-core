package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.AccountMailSender;
import br.com.reservaai.core.shared.exceptions.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserCreationTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AccountMailSender accountMail;

    @InjectMocks
    private UserService service;

    private UserRequest request;

    @BeforeEach
    void setUp() {
        request = new UserRequest("07534", "Vinicius", "vini@gmail.com", Role.WEG);
    }

    private User newUser() {
        return User.builder()
                .registration("07534")
                .name("Vinicius")
                .email("vini@gmail.com")
                .role(Role.WEG)
                .build();
    }

    @Test
    @DisplayName("Should generate a provisional password, encode it, flag the change and e-mail it")
    void shouldRegisterUserWithGeneratedPassword() {
        User user = newUser();
        UserResponse response = mock(UserResponse.class);

        when(mapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString())).thenReturn("hash-bcrypt");
        when(repository.save(user)).thenReturn(user);
        when(mapper.toResponse(user)).thenReturn(response);

        UserResponse result = service.register(request);

        assertSame(response, result);

        ArgumentCaptor<String> rawPassword = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(rawPassword.capture());
        assertEquals(12, rawPassword.getValue().length());
        assertTrue(rawPassword.getValue().matches(".*[A-Z].*"));
        assertTrue(rawPassword.getValue().matches(".*[a-z].*"));
        assertTrue(rawPassword.getValue().matches(".*\\d.*"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repository).save(saved.capture());
        assertEquals("hash-bcrypt", saved.getValue().getPasswordHash());
        assertTrue(saved.getValue().isMustChangePassword());
        assertNotNull(saved.getValue().getCreatedAt());

        verify(accountMail).sendAccountCreated("Vinicius", "vini@gmail.com", "07534", rawPassword.getValue());
    }

    @Test
    @DisplayName("Should throw 409 when the e-mail is already registered")
    void shouldRejectDuplicatedEmail() {
        when(repository.existsByEmailIgnoreCase("vini@gmail.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.register(request));

        verify(repository, never()).save(any(User.class));
        verifyNoInteractions(accountMail);
    }

    @Test
    @DisplayName("Should throw 409 when the registration is already in use")
    void shouldRejectDuplicatedRegistration() {
        when(repository.existsByRegistration("07534")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.register(request));

        verify(repository, never()).save(any(User.class));
        verifyNoInteractions(accountMail);
    }

    @Test
    @DisplayName("Should propagate exception, not map the response and not send the e-mail when saving fails")
    void shouldPropagateExceptionWhenSaveFails() {
        User user = newUser();

        when(mapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString())).thenReturn("hash-bcrypt");
        when(repository.save(user)).thenThrow(new DataIntegrityViolationException("email duplicado"));

        assertThrows(DataIntegrityViolationException.class, () -> service.register(request));

        verify(mapper, never()).toResponse(any(User.class));
        verifyNoInteractions(accountMail);
    }

    @Test
    @DisplayName("Should not save the user when password encoding fails")
    void shouldNotSaveWhenPasswordEncodingFails() {
        User user = newUser();

        when(mapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode(anyString())).thenThrow(new IllegalArgumentException("senha inválida"));

        assertThrows(IllegalArgumentException.class, () -> service.register(request));

        verify(repository, never()).save(any(User.class));
        verify(mapper, never()).toResponse(any(User.class));
    }
}
