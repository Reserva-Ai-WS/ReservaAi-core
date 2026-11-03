package br.com.reservaai.core.identity.internal.auth.dto;

import br.com.reservaai.core.identity.internal.user.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Represents the response payload returned after successful authentication.
 *
 * @param token token the generated JWT token.
 * @param role  the role assigned to the authenticated user.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Schema(description = "Response payload containing authentication information")
public record RecoveryJwtTokenDto(

        @Schema(
                description = "JWT access token generated after successful authentication",
                example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String token,

        @Schema(
                description = "Role assigned to the authenticated user",
                example = "MANAGEMENT",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Role role
) {
}