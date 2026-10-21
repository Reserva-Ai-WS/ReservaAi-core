package br.com.reservaai.core.identity.auth.controller;

import br.com.reservaai.core.identity.auth.dto.LoginUserDto;
import br.com.reservaai.core.identity.auth.dto.RecoveryJwtTokenDto;
import br.com.reservaai.core.identity.auth.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for authentication endpoints.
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

        Cookie tokenCookie = new Cookie("token", token);
        tokenCookie.setHttpOnly(true);
        tokenCookie.setSecure(true);
        tokenCookie.setPath("/");
        tokenCookie.setMaxAge(60 * 60 * 8);
        response.addCookie(tokenCookie);

        Cookie roleCookie = new Cookie("role", role);
        roleCookie.setHttpOnly(true);
        roleCookie.setSecure(true);
        roleCookie.setPath("/");
        roleCookie.setMaxAge(60 * 60 * 8);
        response.addCookie(roleCookie);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        Cookie tokenCookie = new Cookie("token", null);
        tokenCookie.setHttpOnly(true);
        tokenCookie.setSecure(true);
        tokenCookie.setPath("/");
        tokenCookie.setMaxAge(60 * 60 * 8);
        response.addCookie(tokenCookie);

        Cookie roleCookie = new Cookie("role", null);
        roleCookie.setHttpOnly(true);
        roleCookie.setSecure(true);
        roleCookie.setPath("/");
        roleCookie.setMaxAge(60 * 60 * 8);
        response.addCookie(roleCookie);

        return ResponseEntity.noContent().build();
    }
}
