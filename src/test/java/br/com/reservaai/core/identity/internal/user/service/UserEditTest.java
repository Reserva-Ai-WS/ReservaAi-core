package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
public class UserEditTest {
    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @InjectMocks
    private UserService service;

    private UUID userId;
    private UserRequest request;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        request = new UserRequest(
                "54321",
                "Maria Silva",
                "maria.silva@weg.net",
                Role.WEG
        );
    }

    @Test
    @DisplayName("Should update user data, save entity, and return the response")
    void shouldAlterUserData() {
        User existingUser = new User();
        existingUser.setRegistration("12345");
        existingUser.setName("Nome Antigo");
        existingUser.setEmail("antigo@weg.net");
        existingUser.setRole(Role.SENAI);

        UserResponse response = mock(UserResponse.class);

        when(repository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(repository.save(existingUser)).thenReturn(existingUser);
        when(mapper.toResponse(existingUser)).thenReturn(response);

        UserResponse result = service.alterUserData(userId, request, "admin@senai.br");

        assertSame(response, result);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());

        User savedUser = captor.getValue();
        assertEquals("54321", savedUser.getRegistration());
        assertEquals("Maria Silva", savedUser.getName());
        assertEquals("maria.silva@weg.net", savedUser.getEmail());
        assertEquals(Role.WEG, savedUser.getRole());

        verify(repository).findById(userId);
        verify(mapper).toResponse(existingUser);
    }

    @Test
    @DisplayName("Should map the saved entity, not the instance before saving")
    void shouldMapTheSavedEntity() {
        User existingUser = new User();
        User savedUser = mock(User.class);
        UserResponse response = mock(UserResponse.class);

        when(repository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(repository.save(existingUser)).thenReturn(savedUser);
        when(mapper.toResponse(savedUser)).thenReturn(response);

        UserResponse result = service.alterUserData(userId, request, "admin@senai.br");

        assertSame(response, result);

        verify(mapper).toResponse(savedUser);
        verify(mapper, never()).toResponse(existingUser);
    }

    @Test
    @DisplayName("Should throw ForbiddenException and not save when an admin edits their own account")
    void shouldThrowForbiddenWhenEditingOwnAccount() {
        User existingUser = new User();
        existingUser.setEmail("admin@senai.br");
        existingUser.setRegistration("11111");

        when(repository.findById(userId)).thenReturn(Optional.of(existingUser));

        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> service.alterUserData(userId, request, "admin@senai.br")
        );

        assertEquals("Você não pode editar a própria conta.", exception.getMessage());

        verify(repository, never()).save(any(User.class));
        verify(mapper, never()).toResponse(any(User.class));
    }

    @Test
    @DisplayName("Should throw NotFoundException and not save when user does not exist")
    void shouldThrowNotFoundExceptionWhenUserDoesNotExist() {
        when(repository.findById(userId)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> service.alterUserData(userId, request, "admin@senai.br")
        );

        assertEquals("Usuário não foi encontrado!", exception.getMessage());

        verify(repository, never()).save(any(User.class));
        verify(mapper, never()).toResponse(any(User.class));
    }

    @Test
    @DisplayName("Should propagate exception and not map response when saving fails")
    void shouldPropagateExceptionWhenSaveFails() {
        User existingUser = new User();

        when(repository.findById(userId)).thenReturn(Optional.of(existingUser));
        when(repository.save(existingUser))
                .thenThrow(new DataIntegrityViolationException("e-mail duplicado"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.alterUserData(userId, request, "admin@senai.br")
        );

        verify(repository).save(existingUser);
        verify(mapper, never()).toResponse(any(User.class));
    }
}
