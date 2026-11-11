package br.com.reservaai.core.identity.internal.auth.controller;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
                .maxAge(60 * 60 * 8)
                .build();

        ResponseCookie roleCookie = ResponseCookie.from("role", role)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(60 * 60 * 8)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, roleCookie.toString())
                .build();
    }

    /**
     * Resets the password of the user identified by the informed email.
     *
     * @param resetPasswordDto the reset data (email and new password)
     * @return an HTTP 200 response after the password is updated
     */
    @Operation(
            summary = "Reset password",
            description = "Resets the password of the user identified by the informed email."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Password reset successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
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
            @Valid ResetPasswordDto resetPasswordDto
    ) {
        authService.resetPassword(resetPasswordDto);
        return ResponseEntity.ok().build();
    }

    /**
     * Logs out the current user by clearing authentication cookies.
     *
     * @return an HTTP 204 response after clearing the cookies
     */
    @Operation(
            summary = "Log out",
            description = "Clears the authentication and role cookies."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User logged out successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        ResponseCookie tokenCookie = ResponseCookie.from("token", null)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(60 * 60 * 8)
                .build();

        ResponseCookie roleCookie = ResponseCookie.from("role", null)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(60 * 60 * 8)
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, tokenCookie.toString())
                .header(HttpHeaders.SET_COOKIE, roleCookie.toString())
                .build();
    }
}
