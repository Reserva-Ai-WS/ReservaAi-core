package br.com.reservaai.core.identity.internal.user.dto;

import br.com.reservaai.core.identity.internal.user.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
/**
 * Data Transfer Object for user creation requests.
 *
 * @param registration Unique registration code of the user.
 * @param name         Full name of the user.
 * @param email        User's email address.
 * @param passwordHash     Raw password to be hashed by the backend.
 * @param role         User access role in the system.
 * @param createdAt    User creation date in the system.
 */
public record UserRequest(
        @NotBlank(message = "O registration é obrigatório")
        String registration,

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String name,

        @NotBlank(message = "O email é obrigatório")
        String email,

        @NotBlank(message = "O passwordHash é obrigatório")
        String passwordHash,

        @NotBlank(message = "O role é obrigatório")
        Role role,

        @NotBlank(message = "O createdAt é obrigatório")
        LocalDateTime createdAt
) {
}
