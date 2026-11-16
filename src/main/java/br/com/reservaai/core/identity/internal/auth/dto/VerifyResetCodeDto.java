package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Check of the recovery code received by e-mail.
 *
 * @param username the e-mail or the registration of the account
 * @param code     the 6-digit code
 */
@Schema(description = "Check of a password recovery code")
public record VerifyResetCodeDto(

        @NotBlank(message = "Informe o e-mail ou a identificação de usuário!")
        @Size(max = 255, message = "O e-mail ou a identificação de usuário é muito longo!")
        String username,

        @NotBlank(message = "Informe o código!")
        @Pattern(regexp = "\\d{6}", message = "O código deve ter 6 números!")
        @Schema(description = "6-digit code received by e-mail", example = "123456",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String code
) {
}
