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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
 class UserSearchTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    @Test
    @DisplayName("Should find users by search term")
    void shouldFindUsersBySearchTerm(){

        String termo = "Enzo";

        List<User> users = List.of(mock(User.class));

        List<UserResponse> responses = List.of(mock(UserResponse.class));

        when(repository
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        termo, termo, termo
                )).thenReturn(users);


        when(mapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> responseList = service.buscarUsuarios(termo);

        assertNotNull(responseList);
        assertEquals(1,responseList.size());
        assertSame(responses,responseList);

        verify(repository).findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(termo,termo,termo);

        verify(mapper).toResponseList(users);
    }

    @Test
    @DisplayName("Should return empty list when no user is found")
    void shouldReturnEmptyListWhenNoUserIsFound(){

        String termo = "Inexistente";

        when(repository
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        termo, termo, termo
                )).thenReturn(List.of());

        when(mapper.toResponseList(List.of())).thenReturn(List.of());

        List<UserResponse> result = service.buscarUsuarios(termo);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                termo, termo, termo
        );

        verify(mapper).toResponseList(List.of());
    }

    @Test
    @DisplayName("Should list all users when search term is empty")
    void shouldListAllUsersWhenSearchTermIsEmpty() {

        List<User> users = List.of(mock(User.class));

        List<UserResponse> responses = List.of(
                mock(UserResponse.class)
        );

        when(repository.findAll()).thenReturn(users);
        when(mapper.toResponseList(users)).thenReturn(responses);

        List<UserResponse> result = service.buscarUsuarios("");

        assertEquals(1, result.size());

        verify(repository).findAll();
        verify(mapper).toResponseList(users);

        verify(repository, never())
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        anyString(), anyString(), anyString()
                );
    }
}

