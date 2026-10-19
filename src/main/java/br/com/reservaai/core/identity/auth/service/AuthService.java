package br.com.reservaai.core.identity.auth.service;

import br.com.reservaai.core.identity.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.auth.config.SecurityConfiguration;
import br.com.reservaai.core.identity.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

public class AuthService {
    private AuthenticationManager authenticationManager;
    private JwtTokenService jwtTokenService;
    private UserRepository userRepository;
    private SecurityConfiguration securityConfiguration;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenService jwtTokenService, UserRepository userRepository, SecurityConfiguration securityConfiguration) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.userRepository = userRepository;
        this.securityConfiguration = securityConfiguration;
    }

    public RecoveryJwtTokenDto authenticateUser(LoginUserDto loginUserDto) {
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken =
                new UsernamePasswordAuthenticationToken(loginUserDto.username(), loginUserDto.password());

        Authentication authentication = authenticationManager.authenticate(usernamePasswordAuthenticationToken);

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        return new RecoveryJwtTokenDto(jwtTokenService.generateToken(userDetails));
    }
}
