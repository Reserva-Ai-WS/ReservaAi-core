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

        if (userDetails.isPasswordChangeRequired()) {
            throw new br.com.reservaai.core.shared.exceptions.PasswordChangeRequiredException(
                    "Você precisa criar uma nova senha antes de acessar.");
        }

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
     * Replaces the provisional password at the first access (the user cannot log in before that).
     * The provisional password is checked again here, so only whoever received the e-mail can use it.
     *
     * @param dto the username, the provisional password and the new password
     * @throws org.springframework.security.authentication.BadCredentialsException if the username or the
     *         provisional password is wrong (HTTP 401)
     * @throws br.com.reservaai.core.shared.exceptions.ConflictException if the account already has its own
     *         password (HTTP 409)
     */
    @Transactional
    public void firstAccess(br.com.reservaai.core.identity.internal.auth.dto.FirstAccessDto dto) {
        var user = userRepository.findByEmailOrRegistration(dto.username(), dto.username())
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException(
                        "Usuário ou senha inválidos."));

        if (!passwordEncoder.matches(dto.temporaryPassword(), user.getPasswordHash())) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Usuário ou senha inválidos.");
        }
        if (!user.isMustChangePassword()) {
            throw new br.com.reservaai.core.shared.exceptions.ConflictException(
                    "Esta conta não precisa de troca de senha.");
        }
        if (dto.newPassword().equals(dto.temporaryPassword())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "A nova senha deve ser diferente da senha provisória.");
        }

        user.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        accountMail.sendPasswordReset(user.getName(), user.getEmail());
    }

    /**
     * Resets the password on behalf of an authenticated user.
     *
     * @param resetPasswordDto the reset data (email and new password)
     * @param actingUsername   the e-mail or registration of the authenticated user
     * @throws NotFoundException if no user is registered with the informed email
     */
    @Transactional
    public void resetPassword(ResetPasswordDto resetPasswordDto, String actingUsername) {
        var target = userRepository.findByEmail(resetPasswordDto.email())
                .orElseThrow(() -> new NotFoundException(
                        "Nenhum usuário encontrado com o e-mail informado!"));

        boolean self = target.getEmail().equalsIgnoreCase(actingUsername)
                || (target.getRegistration() != null && target.getRegistration().equals(actingUsername));
        boolean admin = userRepository.findRoleByEmailOrRegistration(actingUsername)
                .map(role -> role == br.com.reservaai.core.identity.enums.Role.ADMIN)
                .orElse(false);

        if (!self && !admin) {
            throw new br.com.reservaai.core.shared.exceptions.ForbiddenException(
                    "Você só pode redefinir a sua própria senha.");
        }

        resetPassword(resetPasswordDto);
    }

    /**
     * Resets the password of the user identified by the informed email, without checking who asked.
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
