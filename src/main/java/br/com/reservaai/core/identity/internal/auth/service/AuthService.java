package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.internal.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.internal.auth.dto.ResetPasswordDto;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import br.com.reservaai.core.shared.AccountMailSender;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenBlacklist blacklist;
    private final AccountMailSender accountMail;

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

    /**
     * Ends the session by revoking the token until it would expire.
     *
     * @param token the JWT sent in the request
     */
    public void logout(String token) {
        DecodedJWT decoded = jwtTokenService.verify(token);
        blacklist.revoke(decoded.getId(), decoded.getExpiresAtAsInstant());
    }

    /**
     * Resets the password of the user identified by the informed email.
     * The new password is encoded with BCrypt before being persisted.
     *
     * @param resetPasswordDto the reset data (email and new password)
     * @throws NotFoundException if no user is registered with the informed email
     */
    @Transactional
    public void resetPassword(ResetPasswordDto resetPasswordDto) {
        var user = userRepository.findByEmail(resetPasswordDto.email())
                .orElseThrow(() -> new NotFoundException(
                        "Nenhum usuário encontrado com o e-mail informado!"));

        user.setPasswordHash(passwordEncoder.encode(resetPasswordDto.newPassword()));
        userRepository.save(user);

        accountMail.sendPasswordReset(user.getName(), user.getEmail());
    }
}
