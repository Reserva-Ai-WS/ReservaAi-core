package br.com.reservaai.core.identity;

import br.com.reservaai.core.identity.enums.Role;

import java.util.Collection;
import java.util.List;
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

    /**
     * Finds a user by id.
     *
     * @param id the user's id.
     * @return the user summary, or empty if it does not exist.
     */
    Optional<UserSummary> findById(UUID id);

    /**
     * Finds several users at once, in a single query.
     *
     * @param ids the users' ids
     * @return the summaries of the users found; ids that do not exist are left out
     */
    List<UserSummary> findAllByIds(Collection<UUID> ids);

    /**
     * Ids of every user that has the given role.
     *
     * @param role Profile to filter by (e.g. SENAI).
     * @return Ids of the users with that role; empty when there are none.
     */
    List<UUID> findIdsByRole(String role);

    /**
     * Finds the role of a user by email or registration number.
     *
     * @param username the user's email or registration number
     * @return the user's role, or empty if the user is not found
     */
    String findByRole(String username);
}
