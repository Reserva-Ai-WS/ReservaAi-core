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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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

    private final Pageable pageable = PageRequest.of(0, 20);

    @Test
    @DisplayName("Should return all users mapped to responses")
    void shouldListAllUsers() {

        List<User> users = List.of(mock(User.class), mock(User.class));
        Page<User> userPage = new PageImpl<>(users);
        Page<UserResponse> responses = new PageImpl<>(List.of(
                mock(UserResponse.class),
                mock(UserResponse.class)
        ));

        when(repository.findAll(pageable)).thenReturn(userPage);
        when(mapper.toResponsePage(userPage)).thenReturn(responses);

        Page<UserResponse> result = service.listUsers(pageable);

        assertEquals(2, result.getTotalElements());
        assertSame(responses, result);

        verify(repository).findAll(pageable);
        verify(mapper).toResponsePage(userPage);
    }

    @Test
    @DisplayName("Should return empty page when there are no users")
    void shouldReturnEmptyListWhenThereAreNoUsers() {

        Page<User> userPage = new PageImpl<>(List.of());
        Page<UserResponse> responses = new PageImpl<>(List.of());

        when(repository.findAll(pageable)).thenReturn(userPage);
        when(mapper.toResponsePage(userPage)).thenReturn(responses);

        Page<UserResponse> result = service.listUsers(pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).findAll(pageable);
        verify(mapper).toResponsePage(userPage);
    }

    @Test
    @DisplayName("Should propagate exception when the repository fails")
    void shouldPropagateExceptionWhenRepositoryFails() {

        when(repository.findAll(pageable)).thenThrow(new IllegalStateException("erro no banco"));

        assertThrows(IllegalStateException.class, () -> service.listUsers(pageable));

        verify(repository).findAll(pageable);
        verify(mapper, never()).toResponsePage(any());
    }
}
