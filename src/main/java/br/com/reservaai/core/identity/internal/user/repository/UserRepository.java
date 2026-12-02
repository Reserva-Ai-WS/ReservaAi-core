package br.com.reservaai.core.identity.internal.user.repository;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for User entity management.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * Finds a user by e-mail (ignoring case) or registration number.
     *
     * @param email the e-mail of the user
     * @param registration the registration number of the user
     * @return the matching user, or empty if none matches
     */
    @Query("""
            select u from User u
            where lower(u.email) = lower(:email) or u.registration = :registration
            """)
    Optional<User> findByEmailOrRegistration(@Param("email") String email,
                                            @Param("registration") String registration);

    /**
     * Finds a user by e-mail, ignoring case.
     *
     * @param email the e-mail of the user
     * @return the matching user, or empty if none matches
     */
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmail(@Param("email") String email);

    /**
     * Checks whether a user already has the given e-mail, ignoring case.
     *
     * @param email the e-mail to look for
     * @return {@code true} if the e-mail is already registered
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Checks whether a user already has the given registration number.
     *
     * @param registration the registration number to look for
     * @return {@code true} if the registration number is already registered
     */
    boolean existsByRegistration(String registration);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByRegistrationAndIdNot(String registration, UUID id);

    /**
     * Searches users whose name, registration number or e-mail contains the given terms, ignoring case.
     *
     * @param nome the term to look for in the name
     * @param registration the term to look for in the registration number
     * @param email the term to look for in the e-mail
     * @param pageable the pagination information
     * @return a page of users that match at least one of the terms
     */
    Page<User> findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String nome, String registration, String email, Pageable pageable);

    /**
     * Finds the IDs of all users that have the given role.
     *
     * @param role the role used to filter the users
     * @return the IDs of the users with the role
     */
    @Query("select u.id from User u where u.role = :role")
    List<UUID> findIdsByRole(Role role);

    /**
     * Finds the role of the user identified by e-mail or registration number.
     *
     * @param username E-mail or registration of the user.
     * @return The user's role, or empty if no user matches.
     */
    @Query("""
        select u.role from User u
        where lower(u.email) = lower(:username) or u.registration = :username
        """)
    Optional<Role> findRoleByEmailOrRegistration(@Param("username") String username);
}
