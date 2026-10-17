package br.com.reservaai.core.identity.user.dto;

import br.com.reservaai.core.identity.user.enums.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Data Transfer Object for returning user details.
 *
 * @param id           Unique identifier of the user.
 * @param registration Registration code of the user.
 * @param name         Full name of the user.
 * @param email        Email address of the user.
 * @param role         Access role of the user.
 * @param createdAt    Timestamp when the user was created.
 */
public record UserResponse(

        @Schema(
                name = "Identificador do Usuario",
                example = "1"
        )
        UUID id,

        @Schema(
                name = "Registration do Usuario",
                example = "07534"
        )
        String registration,

        @Schema(
                name = "Name do Usuario",
                example = "Vinicius"
        )
        String name,

        @Schema(
                name = "Email do Usuario",
                example = "vini@gmail.com"
        )
        String email,


        @Schema(
                name = "Role do Usuario",
                example = "WEG"
        )
        Role role,

        @Schema(
                name = "CreatedAt do Usuario",
                example = "01/02/2026"
        )
        LocalDateTime createdAt
) {
}
