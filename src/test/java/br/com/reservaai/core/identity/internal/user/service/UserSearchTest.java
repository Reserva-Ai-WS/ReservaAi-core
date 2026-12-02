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

    private final Pageable pageable = PageRequest.of(0, 20);

    @Test
    @DisplayName("Should find users by search term")
    void shouldFindUsersBySearchTerm(){

        String termo = "Enzo";

        Page<User> users = new PageImpl<>(List.of(mock(User.class)));

        Page<UserResponse> responses = new PageImpl<>(List.of(mock(UserResponse.class)));

        when(repository
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        termo, termo, termo, pageable
                )).thenReturn(users);

        when(mapper.toResponsePage(users)).thenReturn(responses);

        Page<UserResponse> responsePage = service.searchUsers(termo, pageable);

        assertNotNull(responsePage);
        assertEquals(1, responsePage.getTotalElements());
        assertSame(responses, responsePage);

        verify(repository).findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                termo, termo, termo, pageable);

        verify(mapper).toResponsePage(users);
    }

    @Test
    @DisplayName("Should return empty page when no user is found")
    void shouldReturnEmptyListWhenNoUserIsFound(){

        String termo = "Inexistente";

        Page<User> users = new PageImpl<>(List.of());

        when(repository
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        termo, termo, termo, pageable
                )).thenReturn(users);

        when(mapper.toResponsePage(users)).thenReturn(new PageImpl<>(List.of()));

        Page<UserResponse> result = service.searchUsers(termo, pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(repository).findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                termo, termo, termo, pageable
        );

        verify(mapper).toResponsePage(users);
    }

    @Test
    @DisplayName("Should list all users when search term is empty")
    void shouldListAllUsersWhenSearchTermIsEmpty() {

        Page<User> users = new PageImpl<>(List.of(mock(User.class)));
        Page<UserResponse> responses = new PageImpl<>(List.of(mock(UserResponse.class)));

        when(repository.findAll(pageable)).thenReturn(users);
        when(mapper.toResponsePage(users)).thenReturn(responses);

        Page<UserResponse> result = service.searchUsers("", pageable);

        assertEquals(1, result.getTotalElements());

        verify(repository).findAll(pageable);
        verify(mapper).toResponsePage(users);

        verify(repository, never())
                .findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        anyString(), anyString(), anyString(), any()
                );
    }
}
