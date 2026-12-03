package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Final step of the password recovery: the code and the new password.
 *
 * @param username    the e-mail or the registration of the account
 * @param code        the 6-digit code received by e-mail
 * @param newPassword the new password
 */
@Schema(description = "Confirmation of a password recovery")
public record ConfirmPasswordResetDto(

        @NotBlank(message = "Informe o e-mail ou a identificação de usuário!")
        @Size(max = 255, message = "O e-mail ou a identificação de usuário é muito longo!")
        String username,

        @NotBlank(message = "Informe o código!")
        @Pattern(regexp = "\\d{6}", message = "O código deve ter 6 números!")
        String code,

        @NotBlank(message = "A nova senha não pode ser vazia!")
        @Size(min = 6, max = 72, message = "A nova senha deve ter entre 6 e 72 caracteres!")
        @Schema(accessMode = Schema.AccessMode.WRITE_ONLY, example = "NovaSenha@123")
        String newPassword
) {
}
