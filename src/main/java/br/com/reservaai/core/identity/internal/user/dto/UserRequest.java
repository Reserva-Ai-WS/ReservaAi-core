package br.com.reservaai.core.identity.internal.user.dto;

import br.com.reservaai.core.identity.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Represents the request payload required to create a user.
 *
 * @param registration the unique registration code of the user
 * @param name         the full name of the user
 * @param email        the user's email address
 * @param role         the access role assigned to the user
 */
@Schema(description = "Request payload for creating a user")
public record UserRequest(
        @NotBlank(message = "O registration é obrigatório")
        @Pattern(regexp = "\\d{5}", message = "A matrícula deve ter exatamente 5 números")
        @Schema(
                description = "Unique registration code of the user",
                example = "12345",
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
        @Size(max = 150, message = "O email deve ter no máximo 150 caracteres")
        @Schema(
                description = "User's email address",
                example = "carlos.eduardo@empresa.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String email,

        @NotNull(message = "O role é obrigatório")
        @Schema(
                description = "Access role assigned to the user",
                example = "MANAGEMENT",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Role role
) {
}
