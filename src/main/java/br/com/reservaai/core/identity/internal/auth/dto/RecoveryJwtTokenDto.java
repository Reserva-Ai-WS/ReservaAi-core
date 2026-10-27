package br.com.reservaai.core.identity.internal.auth.dto;

import br.com.reservaai.core.identity.internal.user.enums.Role;

/**
 * Data returned to the user after a successful login.
 *
 * @param token the generated JWT token
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
public record RecoveryJwtTokenDto(
        String token,
        Role role
) {
}