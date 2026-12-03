package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload used to replace the provisional password at the first access.
 *
 * @param username          the user's e-mail or registration number
 * @param temporaryPassword the provisional password received by e-mail
 * @param newPassword       the password chosen by the user
 */
@Schema(description = "Request payload to replace the provisional password at the first access")
public record FirstAccessDto(

        @NotBlank(message = "O nome de usuário não pode ser vazio!")
        @Schema(description = "User's email address or registration number",
                example = "usuario@empresa.com", requiredMode = Schema.RequiredMode.REQUIRED)
        String username,

        @NotBlank(message = "A senha provisória não pode ser vazia!")
        @Schema(description = "Provisional password received by e-mail",
                requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
        String temporaryPassword,

        @NotBlank(message = "A nova senha não pode ser vazia!")
        @Size(min = 6, max = 72, message = "A nova senha deve ter entre 6 e 72 caracteres!")
        @Schema(description = "New password chosen by the user",
                requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY)
        String newPassword
) {
}
