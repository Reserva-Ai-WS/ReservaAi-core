package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data sent by the user to reset their password.
 *
 * @param email       the email of the account whose password will be reset
 * @param newPassword the new password to be set for the account
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Schema(description = "Request payload for password reset")
public record ResetPasswordDto(

        @NotBlank(message = "O e-mail não pode ser vazio!")
        @Email(message = "O e-mail informado é inválido!")
        @Schema(
                description = "Email address of the account to reset the password",
                example = "usuario@empresa.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String email,

        @NotBlank(message = "A nova senha não pode ser vazia!")
        @Size(min = 6, message = "A nova senha deve ter pelo menos 6 caracteres!")
        @Schema(
                description = "New password to be set for the account",
                example = "NovaSenha@123",
                requiredMode = Schema.RequiredMode.REQUIRED,
                accessMode = Schema.AccessMode.WRITE_ONLY
        )
        String newPassword
) {
}
