package br.com.reservaai.core.identify.user;

import br.com.reservaai.core.identity.auth.config.SecurityConfiguration;
import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.enums.Role;
import br.com.reservaai.core.identity.user.mapper.UserMapper;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import br.com.reservaai.core.identity.user.service.UserService;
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

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserCreationTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private SecurityConfiguration securityConfiguration;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    private UserRequest request;

    @BeforeEach
    void setUp() {
        request = new UserRequest(
                "07534",
                "Vinicius",
                "vini@gmail.com",
                "senha123",
                Role.WEG,
                LocalDateTime.of(2026, 2, 1, 10, 0)
        );
    }

    @Test
    @DisplayName("Should encode the password, save the user and return the response")
    void shouldRegisterUserWithEncodedPassword() {

        User user = User.builder()
                .registration("07534")
                .name("Vinicius")
                .email("vini@gmail.com")
                .passwordHash("senha123")
                .role(Role.WEG)
                .build();

        UserResponse response = mock(UserResponse.class);

        when(mapper.toEntity(request)).thenReturn(user);
        when(securityConfiguration.passwordEncoder()).thenReturn(passwordEncoder);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(repository.save(user)).thenReturn(user);
        when(mapper.toResponse(user)).thenReturn(response);

        UserResponse result = service.register(request);

        assertSame(response, result);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        assertEquals("hash-bcrypt", captor.getValue().getPasswordHash());
        assertNotEquals("senha123", captor.getValue().getPasswordHash());

        verify(mapper).toEntity(request);
        verify(passwordEncoder).encode("senha123");
        verify(mapper).toResponse(user);
    }

    @Test
    @DisplayName("Should propagate exception and not map response when saving fails")
    void shouldPropagateExceptionWhenSaveFails() {

        User user = User.builder().passwordHash("senha123").build();

        when(mapper.toEntity(request)).thenReturn(user);
        when(securityConfiguration.passwordEncoder()).thenReturn(passwordEncoder);
        when(passwordEncoder.encode("senha123")).thenReturn("hash-bcrypt");
        when(repository.save(user))
                .thenThrow(new DataIntegrityViolationException("email duplicado"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.register(request)
        );

        verify(repository).save(user);
        verify(mapper, never()).toResponse(any(User.class));
    }

    @Test
    @DisplayName("Should not save the user when password encoding fails")
    void shouldNotSaveWhenPasswordEncodingFails() {

        User user = User.builder().passwordHash("senha123").build();

        when(mapper.toEntity(request)).thenReturn(user);
        when(securityConfiguration.passwordEncoder()).thenReturn(passwordEncoder);
        when(passwordEncoder.encode("senha123"))
                .thenThrow(new IllegalArgumentException("senha inválida"));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.register(request)
        );

        verify(repository, never()).save(any(User.class));
        verify(mapper, never()).toResponse(any(User.class));
    }
}