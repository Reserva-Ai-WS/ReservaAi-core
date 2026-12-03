package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.internal.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenService jwtTokenService;

    @InjectMocks
    private AuthService service;

    private LoginUserDto request;

    @BeforeEach
    void setUp() {
        request = new LoginUserDto("user@email.com", "123456");
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void shouldReturnTokenAndRoleWhenCredentialsAreValid(Role role) {
        // Arrange
        UserDetailsImpl userDetails = mock(UserDetailsImpl.class);
        Authentication authentication = mock(Authentication.class);

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        )).thenReturn(authentication);

        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.getRole()).thenReturn(role);
        when(jwtTokenService.generateToken(userDetails)).thenReturn("fake-jwt-token");

        // Act
        RecoveryJwtTokenDto result = service.authenticateUser(request);

        // Assert
        assertNotNull(result);
        assertEquals("fake-jwt-token", result.token());
        assertEquals(role, result.role());

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);

        verify(authenticationManager).authenticate(captor.capture());
        assertEquals("user@email.com", captor.getValue().getPrincipal());
        assertEquals("123456", captor.getValue().getCredentials());

        verify(jwtTokenService).generateToken(userDetails);
    }

    @Test
    void shouldAskForPasswordChangeWhenUserStillHasProvisionalPassword() {
        UserDetailsImpl userDetails = mock(UserDetailsImpl.class);
        Authentication authentication = mock(Authentication.class);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.isPasswordChangeRequired()).thenReturn(true);

        assertThrows(
                br.com.reservaai.core.shared.exceptions.PasswordChangeRequiredException.class,
                () -> service.authenticateUser(request)
        );

        verify(jwtTokenService, never()).generateToken(any());
    }

    @Test
    void shouldThrowExceptionWhenCredentialsAreInvalid() {
        // Arrange
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // Act
        assertThrows(
                BadCredentialsException.class,
                () -> service.authenticateUser(request)
        );

        // Assert
        verify(authenticationManager).authenticate(any());
        verify(jwtTokenService, never()).generateToken(any());
    }
}