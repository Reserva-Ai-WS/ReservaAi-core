package br.com.reservaai.core.identity.internal.user.dto;

import br.com.reservaai.core.identity.internal.user.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents the response payload containing user details.
 *
 * @param id the unique identifier of the user
 * @param registration the registration code of the user
 * @param name the full name of the user
 * @param email the email address of the user
 * @param role the access role assigned to the user
 * @param createdAt the date and time when the user was created
 */
@Schema(description = "Response payload containing user details")
public record UserResponse(

        @Schema(
                description = "Unique identifier of the user",
                example = "550e8400-e29b-41d4-a716-446655440000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        UUID id,

        @Schema(
                description = "Registration code of the user",
                example = "07534",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String registration,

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
        Role role,

        @Schema(
                description = "Date and time when the user was created",
                example = "2026-02-01T14:30:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime createdAt
) {
}
