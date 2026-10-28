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
     * Finds a user by their ID.
     *
     * @param id the user's ID
     * @return the user summary, or empty if it does not exist
     */
    Optional<UserSummary> findById(UUID id);

    /**
     * Finds a user by their email.
     *
     * @param email the user's email
     * @return the user summary, or empty if it does not exist
     */
    Optional<UserSummary> findByEmail(String email);
}
