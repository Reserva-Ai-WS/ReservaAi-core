package br.com.reservaai.core.identity.internal.auth.controller;

import br.com.reservaai.core.identity.internal.auth.dto.ConfirmPasswordResetDto;
import br.com.reservaai.core.identity.internal.auth.dto.FirstAccessDto;
import br.com.reservaai.core.identity.internal.auth.dto.ForgotPasswordDto;
import br.com.reservaai.core.identity.internal.auth.dto.VerifyResetCodeDto;
import br.com.reservaai.core.identity.internal.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.internal.auth.dto.ResetPasswordDto;
import br.com.reservaai.core.identity.internal.auth.service.AuthService;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.auth.service.LoginAttemptLimiter;
import br.com.reservaai.core.identity.internal.auth.service.PasswordResetLimiter;
import br.com.reservaai.core.shared.exceptions.PasswordChangeRequiredException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for authentication endpoints.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Endpoints for user authentication and session management")
public class AuthController {

    private final AuthService authService;
    private final LoginAttemptLimiter loginLimiter;
    private final PasswordResetLimiter passwordResetLimiter;

    /**
     * Whether the client address comes from the {@code X-Forwarded-For} header (set by the front-end server
     * that calls this API). Turn it off if this API is reachable directly by clients.
     */
    @Value("${security.login.trust-forwarded-for:false}")
    private boolean trustForwardedFor;

    /**
     * Authenticates a user and creates authentication cookies.
     *
     * @param loginUserDto the login credentials
     * @return an HTTP 200 response containing authentication cookies
     */
    @Operation(
            summary = "Log in",
            description = "Authenticates a user and sets the JWT and role cookies."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User authenticated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Invalid username or password"),
            @ApiResponse(responseCode = "428", description = "Provisional password: the user must choose a new one (first access)"),
            @ApiResponse(responseCode = "429", description = "Too many wrong attempts: the account or the address is blocked for a while (Retry-After header)"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/login")
    public ResponseEntity<Void> login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "User credentials required for authentication",
                    required = true
            )
            @RequestBody
            @Valid LoginUserDto loginUserDto,
            HttpServletRequest request
    ) {
        String ip = clientIp(request);
        loginLimiter.checkAllowed(ip, loginUserDto.username());

        try {
            var auth = authService.authenticateUser(loginUserDto);
            loginLimiter.recordSuccess(loginUserDto.username());
            return sessionCookies(auth);
        } catch (PasswordChangeRequiredException e) {
            // the password was right (it is the provisional one): this is not a failed guess
            loginLimiter.recordSuccess(loginUserDto.username());
            throw e;
        } catch (AuthenticationException e) {
            loginLimiter.recordFailure(ip, loginUserDto.username());
            throw e;
        }
    }

    /**
     * Confirms that the token sent in the request is still valid.
     *
     * @return an HTTP 204 response when the session is valid
     */
    @Operation(summary = "Validate session", description = "Returns 204 while the token is valid; 401 otherwise.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Session is valid"),
            @ApiResponse(responseCode = "401", description = "Token invalid, expired or revoked")
    })
    @GetMapping("/validate")
    public ResponseEntity<Void> validate() {
        return ResponseEntity.noContent().build();
    }

    /**
     * Replaces the provisional password at the first access.
     *
     * @param dto the username, the provisional password and the new password
     * @return an HTTP 200 response with the authentication cookies: the user is logged in right after the change
     */
    @Operation(
            summary = "First access",
            description = "Replaces the provisional password received by e-mail and logs the user in (JWT and role cookies). "
                    + "Login answers 428 until this is done."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password changed; the JWT and role cookies are set"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Invalid username or provisional password"),
            @ApiResponse(responseCode = "409", description = "The account does not need a password change"),
            @ApiResponse(responseCode = "429", description = "Too many wrong attempts: blocked for a while (Retry-After header)")
    })
    @PostMapping("/first-access")
    public ResponseEntity<Void> firstAccess(@RequestBody @Valid FirstAccessDto dto, HttpServletRequest request) {
        String ip = clientIp(request);
        loginLimiter.checkAllowed(ip, dto.username());

        try {
            var auth = authService.firstAccess(dto);
            loginLimiter.recordSuccess(dto.username());
            return sessionCookies(auth);
        } catch (AuthenticationException e) {
            // wrong username or provisional password
            loginLimiter.recordFailure(ip, dto.username());
            throw e;
        }
    }

    /**
     * Finds the address of the client, used to limit wrong attempts.
     *
     * @param request the HTTP request
     * @return the first address of {@code X-Forwarded-For} when it is trusted and present; otherwise the
     *         address of the connection
     */
    private String clientIp(HttpServletRequest request) {
        if (trustForwardedFor) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    /**
     * Sends a recovery code by e-mail (step 1 of "forgot my password").
     *
     * @param dto     the e-mail or registration of the account
     * @param request the HTTP request used to resolve the client IP address
     * @return an HTTP 200 response, even when the account does not exist
     */
    @Operation(summary = "Forgot password",
            description = "Sends a 6-digit code (valid for 10 minutes) to the e-mail of the account. "
                    + "Always answers 200, so it does not reveal which accounts exist.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Request received"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "429", description = "Too many password reset requests: blocked for a while (Retry-After header)")
    })
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestBody @Valid ForgotPasswordDto dto, HttpServletRequest request) {
        passwordResetLimiter.acquire(clientIp(request), dto.username());
        authService.requestPasswordReset(dto.username());
        return ResponseEntity.ok().build();
    }

    /**
     * Checks the recovery code (step 2), so the front can open the new password form.
     *
     * @param dto the account and the code
     * @return an HTTP 200 response when the code is valid
     */
    @Operation(summary = "Check recovery code",
            description = "Returns 200 if the code is valid; 400 if wrong or expired (5 wrong attempts invalidate it).")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Valid code"),
            @ApiResponse(responseCode = "400", description = "Invalid or expired code")
    })
    @PostMapping("/forgot-password/verify")
    public ResponseEntity<Void> verifyResetCode(@RequestBody @Valid VerifyResetCodeDto dto) {
        authService.verifyResetCode(dto.username(), dto.code());
        return ResponseEntity.ok().build();
    }

    /**
     * Sets the new password with the recovery code (step 3).
     *
     * @param dto the account, the code and the new password
     * @return an HTTP 200 response after the password is changed
     */
    @Operation(summary = "Set new password with code",
            description = "Changes the password when the code is valid. The code is discarded afterwards.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password changed"),
            @ApiResponse(responseCode = "400", description = "Invalid data or invalid/expired code")
    })
    @PostMapping("/forgot-password/reset")
    public ResponseEntity<Void> confirmPasswordReset(@RequestBody @Valid ConfirmPasswordResetDto dto) {
        authService.confirmPasswordReset(dto);
        return ResponseEntity.ok().build();
    }

    /**
     * Builds the 200 response that sets the token and role cookies.
     *
     * @param auth the token and the role of the authenticated user
     * @return an HTTP 200 response with the authentication cookies
     */
    private ResponseEntity<Void> sessionCookies(br.com.reservaai.core.identity.internal.auth.dto.RecoveryJwtTokenDto auth) {
        String token = auth.token();
        String role = String.valueOf(auth.role());

        ResponseCookie tokenCookie = ResponseCookie.from("token", token)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(JwtTokenService.SESSION_DURATION)
                .build();

        ResponseCookie roleCookie = ResponseCookie.from("role", role)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(JwtTokenService.SESSION_DURATION)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, roleCookie.toString())
                .build();
    }

    /**
     * Resets the password of the user identified by the informed email.
     *
     * Only the account owner or an administrator can reset a password.
     *
     * @param resetPasswordDto the reset data (email and new password)
     * @param authentication the authentication of the user making the request
     * @return an HTTP 200 response after the password is updated
     */
    @Operation(
            summary = "Reset password",
            description = "Resets the password of the user identified by the informed email."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password reset successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "403", description = "The user cannot reset the password of another account"),
            @ApiResponse(responseCode = "404", description = "No user found with the informed email"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Data required to reset the password",
                    required = true
            )
            @RequestBody
            @Valid ResetPasswordDto resetPasswordDto,
            org.springframework.security.core.Authentication authentication
    ) {
        authService.resetPassword(resetPasswordDto, authentication.getName());
        return ResponseEntity.ok().build();
    }

    /**
     * Logs out the current user by clearing authentication cookies.
     *
     * @return an HTTP 204 response after clearing the cookies
     */
    @Operation(
            summary = "Logout",
            description = "Clears the authentication and role cookies."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User logged out successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {

        if (authorization != null && authorization.toLowerCase().startsWith("bearer ")) {
            authService.logout(authorization.substring(7).trim());
        }

        ResponseCookie tokenCookie = ResponseCookie.from("token", "")
                .httpOnly(true).secure(true).path("/").sameSite("Lax").maxAge(0).build();
        ResponseCookie roleCookie = ResponseCookie.from("role", "")
                .httpOnly(true).secure(true).path("/").sameSite("Lax").maxAge(0).build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, tokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, roleCookie.toString())
                .build();
    }
}
