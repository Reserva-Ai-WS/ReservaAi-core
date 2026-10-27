package br.com.reservaai.core.identity.internal.user.dto;

import br.com.reservaai.core.identity.internal.user.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Represents the request payload required to create a user.
 *
 * @param registration the unique registration code of the user
 * @param name the full name of the user
 * @param email the user's email address
 * @param passwordHash the raw password to be hashed by the backend
 * @param role the access role assigned to the user
 * @param createdAt the date and time when the user was created
 */
@Schema(description = "Request payload for creating a user")
public record UserRequest(
        @NotBlank(message = "O registration é obrigatório")
        @Schema(
                description = "Unique registration code of the user",
                example = "USR001",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String registration,

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        @Schema(
                description = "Full name of the user",
                example = "Carlos Eduardo",
                maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String name,

        @NotBlank(message = "O email é obrigatório")
        @Email(message = "O email informado é inválido")
        @Schema(
                description = "User's email address",
                example = "carlos.eduardo@empresa.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String email,

        @NotBlank(message = "O passwordHash é obrigatório")
        @Schema(
                description = "Raw password provided for user creation. The backend must hash it before storing it.",
                example = "********",
                requiredMode = Schema.RequiredMode.REQUIRED,
                accessMode = Schema.AccessMode.WRITE_ONLY
        )
        String passwordHash,

        @NotBlank(message = "O role é obrigatório")
        @NotNull(message = "O role é obrigatório")
        @Schema(
                description = "Access role assigned to the user",
                example = "MANAGEMENT",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Role role,

        @NotBlank(message = "O createdAt é obrigatório")
        @NotNull(message = "O createdAt é obrigatório")
        @Schema(
                description = "Date and time when the user was created",
                example = "2026-10-26T14:30:00",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        LocalDateTime createdAt
) {
}
