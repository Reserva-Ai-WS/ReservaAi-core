package br.com.reservaai.core.identity.internal.auth.controller;

import br.com.reservaai.core.identity.internal.auth.dto.FirstAccessDto;
import br.com.reservaai.core.identity.internal.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.internal.auth.dto.ResetPasswordDto;
import br.com.reservaai.core.identity.internal.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/login")
    public ResponseEntity<Void> login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "User credentials required for authentication",
                    required = true
            )
            @RequestBody
            @Valid LoginUserDto loginUserDto
    ) {
        var auth = authService.authenticateUser(loginUserDto);
        String token = auth.token();
        String role = String.valueOf(auth.role());

        ResponseCookie tokenCookie = ResponseCookie.from("token", token)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(60 * 30)
                .build();

        ResponseCookie roleCookie = ResponseCookie.from("role", role)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(60 * 30)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, roleCookie.toString())
                .build();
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
     * @return an HTTP 204 response; the user must then log in with the new password
     */
    @Operation(
            summary = "First access",
            description = "Replaces the provisional password received by e-mail. Login answers 428 until this is done."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Password changed; log in again"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Invalid username or provisional password"),
            @ApiResponse(responseCode = "409", description = "The account does not need a password change")
    })
    @PostMapping("/first-access")
    public ResponseEntity<Void> firstAccess(@RequestBody @Valid FirstAccessDto dto) {
        authService.firstAccess(dto);
        return ResponseEntity.noContent().build();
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
