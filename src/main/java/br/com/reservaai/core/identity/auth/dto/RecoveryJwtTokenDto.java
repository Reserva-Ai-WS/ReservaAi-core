package br.com.reservaai.core.identity.auth.dto;

/**
 * Data returned to the user after a successful login.
 *
 * @param token the generated JWT token
 */
public record RecoveryJwtTokenDto(
        String token
) {
}