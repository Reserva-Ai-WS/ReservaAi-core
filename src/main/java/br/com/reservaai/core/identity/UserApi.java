package br.com.reservaai.core.identity;

import java.util.Optional;
import java.util.UUID;

/**
 * Public API of the identity module.
 * It is the only entry point other modules may use to access user data.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public interface UserApi {

    /**
     * Finds a user by their email.
     *
     * @param username the user's username.
     * @return the user summary, or empty if it does not exist.
     */
    Optional<UserSummary> findByEmailOrRegistration(String username);
}
