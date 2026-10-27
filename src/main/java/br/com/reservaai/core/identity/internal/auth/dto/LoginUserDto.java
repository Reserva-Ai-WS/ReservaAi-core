package br.com.reservaai.core.identity.internal.auth.dto;

/**
 * Data sent by the user to log in.
 *
 * @param username the user's email or registration number
 * @param password the user's password
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
public record LoginUserDto(
        String username,
        String password
) {
}