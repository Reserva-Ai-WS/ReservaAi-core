package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.internal.auth.dto.RecoveryJwtTokenDto;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;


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
