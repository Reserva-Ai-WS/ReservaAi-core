package br.com.reservaai.core.identity.auth.controller;

import br.com.reservaai.core.identity.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
 * @author Vinícius gabriel Zick
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Logs the user in and returns a JWT token.
     *
     * @param loginUserDto the login data (username and password)
     * @return the token with HTTP status 200 (OK)
     */
    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestBody LoginUserDto loginUserDto,
                                                     HttpServletResponse response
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

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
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
