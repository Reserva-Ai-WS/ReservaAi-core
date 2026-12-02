package br.com.reservaai.core.identity.internal.auth.service;

import org.springframework.security.access.prepost.PreAuthorize;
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
    private final PasswordResetCodes resetCodes;
    private final PasswordResetLimiter resetLimiter;

    /**
     * Checks the user's credentials and generates a JWT token.
     *
     * @param loginUserDto the login data (username and password)
     * @return an object with the generated token
     */
    @PreAuthorize("permitAll()")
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
    @PreAuthorize("isAuthenticated()")
    public void logout(String token) {
        DecodedJWT decoded = jwtTokenService.verify(token);
        blacklist.revoke(decoded.getId(), decoded.getExpiresAtAsInstant());
    }

    /**
     * Replaces the provisional password at the first access (the user cannot log in before that).
     * The provisional password is checked again here, so only whoever received the e-mail can use it.
     *
     * @param dto the username, the provisional password and the new password
     * @return the token and the role of the user, who is logged in right after the change
     * @throws org.springframework.security.authentication.BadCredentialsException if the username or the
     *         provisional password is wrong (HTTP 401)
     * @throws br.com.reservaai.core.shared.exceptions.ConflictException if the account already has its own
     *         password (HTTP 409)
     */
    @PreAuthorize("permitAll()")
    @Transactional
    public RecoveryJwtTokenDto firstAccess(br.com.reservaai.core.identity.internal.auth.dto.FirstAccessDto dto) {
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

        return new RecoveryJwtTokenDto(jwtTokenService.generateToken(new UserDetailsImpl(user)), user.getRole());
    }

    /**
     * Sends a 6-digit recovery code to the e-mail of the account. It answers the same way when the
     * account does not exist, so the endpoint does not reveal which users are registered.
     *
     * @param username the e-mail or the registration of the account
     */
    @PreAuthorize("permitAll()")
    @Transactional(readOnly = true)
    public void requestPasswordReset(String username) {
        userRepository.findByEmailOrRegistration(username.trim(), username.trim())
                .filter(user -> resetLimiter.tryConsumeEmail(user.getEmail()))
                .ifPresent(user -> accountMail.sendPasswordResetCode(
                        user.getName(), user.getEmail(), resetCodes.issue(user.getEmail())));
    }

    /**
     * Checks the recovery code, without consuming it (the front uses it to open the new password step).
     *
     * @param username the e-mail or the registration of the account
     * @param code     the 6-digit code
     * @throws org.springframework.web.server.ResponseStatusException 400 if the code is wrong or expired
     */
    @PreAuthorize("permitAll()")
    public void verifyResetCode(String username, String code) {
        var user = findForReset(username);
        if (user == null || !resetCodes.verify(user.getEmail(), code)) {
            throw invalidCode();
        }
    }

    /**
     * Sets the new password using the recovery code, which is discarded afterwards.
     *
     * @param dto the account, the code and the new password
     * @throws org.springframework.web.server.ResponseStatusException 400 if the code is wrong or expired
     */
    @PreAuthorize("permitAll()")
    @Transactional
    public void confirmPasswordReset(br.com.reservaai.core.identity.internal.auth.dto.ConfirmPasswordResetDto dto) {
        var user = findForReset(dto.username());
        if (user == null || !resetCodes.verify(user.getEmail(), dto.code())) {
            throw invalidCode();
        }

        user.setPasswordHash(passwordEncoder.encode(dto.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        resetCodes.consume(user.getEmail());

        accountMail.sendPasswordReset(user.getName(), user.getEmail());
    }

    private br.com.reservaai.core.identity.internal.user.entity.User findForReset(String username) {
        return userRepository.findByEmailOrRegistration(username.trim(), username.trim()).orElse(null);
    }

    private org.springframework.web.server.ResponseStatusException invalidCode() {
        return new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Código inválido ou expirado.");
    }

    /**
     * Resets the password on behalf of an authenticated user.
     *
     * @param resetPasswordDto the reset data (email and new password)
     * @param actingUsername   the e-mail or registration of the authenticated user
     * @throws NotFoundException if no user is registered with the informed email
     */
    @PreAuthorize("isAuthenticated()")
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
    @PreAuthorize("hasRole('ADMIN')")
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
