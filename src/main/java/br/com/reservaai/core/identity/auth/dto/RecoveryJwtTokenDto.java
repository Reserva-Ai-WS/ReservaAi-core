package br.com.reservaai.core.identity.auth.dto;

import br.com.reservaai.core.identity.user.enums.Role;

/**
 * Data returned to the user after a successful login.
 *
 * @param token the generated JWT token
 */
public record RecoveryJwtTokenDto(
        String token,
        Role role
) {
}