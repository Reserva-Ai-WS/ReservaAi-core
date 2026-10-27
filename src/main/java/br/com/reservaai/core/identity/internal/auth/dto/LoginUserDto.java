package br.com.reservaai.core.identity.internal.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Data sent by the user to log in.
 *
 * @param username the user's email or registration number
 * @param password the user's password
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Schema(description = "Request payload for user authentication")
public record LoginUserDto(

        @NotBlank(message = "O nome de usuário não pode ser vazio!")
        @Schema(
                description = "User's email address or registration number",
                example = "usuario@empresa.com",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String username,

        @NotBlank(message = "A senha não pode ser vazia!")
        @Schema(
                description = "User's password",
                example = "321@Manter",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String password

) {
}