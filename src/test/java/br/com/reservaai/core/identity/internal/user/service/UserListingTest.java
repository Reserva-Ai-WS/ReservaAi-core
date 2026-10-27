package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserListingTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    @Test
    @DisplayName("Should return all users mapped to responses")
    void shouldListAllUsers() {

        List<User> users = List.of(mock(User.class), mock(User.class));
        List<UserResponse> responses = List.of(
                mock(UserResponse.class),
                mock(UserResponse.class)
        );

        when(repository.findAll()).thenReturn(users);
        when(mapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> result = service.listarUsuarios();

        assertEquals(2, result.size());
        assertSame(responses, result);

        verify(repository).findAll();
        verify(mapper).toResponseList(users);
    }

    @Test
    @DisplayName("Should return empty list when there are no users")
    void shouldReturnEmptyListWhenThereAreNoUsers() {

        when(repository.findAll()).thenReturn(List.of());
        when(mapper.toResponseList(List.of())).thenReturn(List.of());

        List<UserResponse> result = service.listarUsuarios();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).findAll();
        verify(mapper).toResponseList(List.of());
    }

    @Test
    @DisplayName("Should propagate exception when the repository fails")
    void shouldPropagateExceptionWhenRepositoryFails() {

        when(repository.findAll()).thenThrow(new IllegalStateException("erro no banco"));

        assertThrows(IllegalStateException.class, () -> service.listarUsuarios());

        verify(repository).findAll();
        verify(mapper, never()).toResponseList(anyList());
    }
}
