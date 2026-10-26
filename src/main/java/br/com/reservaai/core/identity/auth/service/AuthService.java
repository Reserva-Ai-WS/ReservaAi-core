package br.com.reservaai.core.identity.auth.service;

import br.com.reservaai.core.identity.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.auth.config.SecurityConfiguration;
import br.com.reservaai.core.identity.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Service responsible for the user login.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    /**
     * Creates the authentication service.
     *
     * @param authenticationManager the manager that checks the credentials
     * @param jwtTokenService the service that generates JWT tokens
     */
    public AuthService(AuthenticationManager authenticationManager, JwtTokenService jwtTokenService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
    }

    /**
     * Checks the user's credentials and generates a JWT token.
     *
     * @param loginUserDto the login data (username and password)
     * @return an object with the generated token
     */
    public RecoveryJwtTokenDto authenticateUser(LoginUserDto loginUserDto) {
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken =
                new UsernamePasswordAuthenticationToken(loginUserDto.username(), loginUserDto.password());

        Authentication authentication = authenticationManager.authenticate(usernamePasswordAuthenticationToken);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        return new RecoveryJwtTokenDto(jwtTokenService.generateToken(userDetails), userDetails.getRole());
    }
}
