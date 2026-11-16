package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request of a recovery code for a forgotten password.
 *
 * @param username the e-mail or the registration of the account
 */
@Schema(description = "Request of a password recovery code")
public record ForgotPasswordDto(

        @NotBlank(message = "Informe o e-mail ou a identificação de usuário!")
        @Size(max = 255, message = "O e-mail ou a identificação de usuário é muito longo!")
        @Schema(description = "E-mail or registration of the account", example = "usuario@empresa.com",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String username
) {
}
