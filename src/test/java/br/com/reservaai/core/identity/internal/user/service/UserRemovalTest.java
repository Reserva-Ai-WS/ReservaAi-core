package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class UserRemovalTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ApplicationEventPublisher events;

    @InjectMocks
    private UserService service;

    @Test
    @DisplayName("Should delete the user when it exists")
    void shouldRemoveUserWhenItExists() {

        UUID id = UUID.randomUUID();
        User user = mock(User.class);

        when(repository.findById(id)).thenReturn(Optional.of(user));

        service.removeUser(id);

        verify(repository).findById(id);
        verify(repository).delete(user);
    }

    @Test
    @DisplayName("Should throw exception when the user to remove does not exist")
    void shouldThrowExceptionWhenUserDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(repository.findById(id)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.removeUser(id)
        );

        assertEquals(
                "O usuário que iria ser deletado não foi encontrado",
                exception.getMessage()
        );

        verify(repository).findById(id);
        verify(repository, never()).delete(any(User.class));
        verify(repository, never()).deleteById(any(UUID.class));
    }
}
