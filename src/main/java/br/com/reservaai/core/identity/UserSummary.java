package br.com.reservaai.core.identity;

import br.com.reservaai.core.identity.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

/**
 * User data shared with other modules.
 * Does not include sensitive information such as the password.
 *
 * @param id    the user's ID
 * @param name  the user's full name
 * @param email the user's email
 * @param role  the user's access role (WEG, SENAI, ADMIN or MANAGEMENT)
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public record UserSummary(

        @Schema(
                description = "Unique identifier of the user",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID id,

        @Schema(
                description = "Full name of the user",
                example = "Vinicius Dunkin",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String name,

        @Schema(
                description = "Email address of the user",
                example = "vini@gmail.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String email,

        @Schema(
                description = "Access role assigned to the user",
                example = "WEG",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Role role
) {

    /**
     * Gives the role as text, so other modules do not need to depend on the {@link Role} type.
     *
     * @return the role name, or {@code null} when the user has no role
     */
    public String roleName() {
        return role == null ? null : role.name();
    }
}
