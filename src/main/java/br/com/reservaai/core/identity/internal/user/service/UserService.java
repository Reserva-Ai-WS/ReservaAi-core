package br.com.reservaai.core.identity.internal.user.service;

import org.springframework.security.access.prepost.PreAuthorize;
import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserRemovedEvent;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.AccountMailSender;
import br.com.reservaai.core.shared.exceptions.ConflictException;
import br.com.reservaai.core.shared.exceptions.ForbiddenException;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Service class responsible for managing user business logic and operations.
 */
@Service
@RequiredArgsConstructor
public class UserService implements UserApi {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final AccountMailSender accountMail;
    private final ApplicationEventPublisher events;

    private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();

    /**
     * Finds a user by Username and returns a summarized view of their data.
     *
     * @param username Username address used to look up the user.
     * @return An {@link Optional} containing a {@link UserSummary} with the user's id, name, email and role,
     *         or an empty {@link Optional} if no user is found with the given username.
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findByEmailOrRegistration(String username) {
        return repository.findByEmailOrRegistration(username, username)
                .map(user -> new UserSummary(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole()
                ));
    }

    /**
     * Finds a user by id and returns a summarized view of their data.
     *
     * @param id the user's id.
     * @return an {@link Optional} with the {@link UserSummary}, or empty if the user does not exist.
     */
    @PreAuthorize("permitAll()")
    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findById(UUID id) {
        return repository.findById(id)
                .map(user -> new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }

    /**
     * Finds several users at once, in a single query, and returns a summarized view of their data.
     *
     * @param ids the users' ids
     * @return the summaries of the users found; ids that do not exist are left out
     */
    @PreAuthorize("permitAll()")
    @Override
    @Transactional(readOnly = true)
    public List<UserSummary> findAllByIds(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return repository.findAllById(ids).stream()
                .map(user -> new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()))
                .toList();
    }

    /**
     * Ids of every user that has the given role.
     *
     * @param role Profile to filter by (e.g. SENAI).
     * @return Ids of the users with that role; empty when there are none.
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public List<UUID> findIdsByRole(String role) {
        return repository.findIdsByRole(Role.valueOf(role));
    }

    /**
     * Finds the role of a user by email or registration number.
     *
     * @param username the user's email or registration number
     * @return the user's role, or empty if the user is not found
     */
    @PreAuthorize("isAuthenticated()")
    @Override
    @Transactional(readOnly = true)
    public String findByRole(String username){
        Role role = repository.findRoleByEmailOrRegistration(username)
                .orElseThrow(() -> new UsernameNotFoundException("Nome de usuário não encontrado!"));

        return role.toString();
    }

    /**
     * Registers a new user in the system after validating email and registration uniqueness.
     * A random provisional password is generated, e-mailed to the user and must be changed
     * at the first login.
     *
     * @param requestDTO Payload containing user registration details.
     * @return {@link UserResponse} containing details of the saved user.
     * @throws ConflictException if the e-mail or the registration number is already in use (HTTP 409)
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserResponse register(UserRequest requestDTO){
        if (repository.existsByEmailIgnoreCase(requestDTO.email().trim())) {
            throw new ConflictException("Já existe um usuário com esse e-mail.");
        }
        if (repository.existsByRegistration(requestDTO.registration().trim())) {
            throw new ConflictException("Já existe um usuário com essa matrícula.");
        }

        User user = mapper.toEntity(requestDTO);
        String provisionalPassword = generateProvisionalPassword();
        user.setPasswordHash(passwordEncoder.encode(provisionalPassword));
        user.setMustChangePassword(true);

        user.setCreatedAt(LocalDateTime.now());

        User userSave  = repository.save(user);

        accountMail.sendAccountCreated(userSave.getName(), userSave.getEmail(),
                userSave.getRegistration(), provisionalPassword);

        return mapper.toResponse(userSave);

    }

    /**
     * Generates the random provisional password sent to a new user by e-mail.
     * It has 12 characters and always mixes upper case letters, lower case letters and digits.
     *
     * @return the password in clear text
     */
    private String generateProvisionalPassword() {
        String upper = "ABCDEFGHJKLMNPQRSTUVWXYZ";
        String lower = "abcdefghijkmnopqrstuvwxyz";
        String digits = "23456789";
        String all = upper + lower + digits;

        List<Character> chars = new java.util.ArrayList<>();
        chars.add(upper.charAt(RANDOM.nextInt(upper.length())));
        chars.add(lower.charAt(RANDOM.nextInt(lower.length())));
        chars.add(digits.charAt(RANDOM.nextInt(digits.length())));
        while (chars.size() < 12) {
            chars.add(all.charAt(RANDOM.nextInt(all.length())));
        }
        java.util.Collections.shuffle(chars, RANDOM);

        StringBuilder password = new StringBuilder();
        chars.forEach(password::append);
        return password.toString();
    }

    /**
     * Searches users by name, registration number or e-mail.
     * When the term is {@code null} or blank, all users are returned.
     *
     * @param termo the text to look for, ignoring case
     * @return the list of {@link UserResponse} DTOs that match the term
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<UserResponse> searchUsers(String termo){

        if (termo == null || termo.isBlank()){
            return listUsers();
        }

        String busca = termo.trim();

        List<User> users = repository.findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(busca,busca,busca);

        return mapper.toResponseList(users);
    }

    /**
     * Retrieves all users registered in the database and maps them to response DTOs.
     *
     * @return List of {@link UserResponse} DTOs representing all system users.
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(){
        List<User> usuarios = repository.findAll();

        return mapper.toResponseList(usuarios);
    }

    /**
     * Removes a user from the system by their email.
     *
     * @param email Email of the user to remove.
     * @throws NotFoundException If no user is found with the given email (HTTP 404).
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void removeUser(String email){
        User usuario = repository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("O usuário que iria ser deletado não foi encontrado"));

        events.publishEvent(new UserRemovedEvent(usuario.getId()));
        repository.delete(usuario);
    }

    /**
     * Removes a user on behalf of another one, refusing self-removal (RN-49).
     *
     * @param email          Email of the user to remove.
     * @param actingUsername the e-mail or registration number of the authenticated user
     * @throws ForbiddenException if the authenticated user is trying to remove their own account (HTTP 403)
     * @throws NotFoundException  If no user is found with the given email (HTTP 404).
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void removeUser(String email, String actingUsername){
        boolean self = actingUsername != null && repository.findByEmailOrRegistration(actingUsername, actingUsername)
                .map(user -> user.getEmail().equalsIgnoreCase(email))
                .orElse(false);

        if (self) {
            throw new ForbiddenException("Você não pode excluir a própria conta.");
        }

        removeUser(email);
    }

    /**
     * Updates an existing user's data by their unique identifier.
     *
     * @param id             the unique identifier (UUID) of the user to update
     * @param request        the request payload containing the updated user data
     * @param actingUsername the e-mail or registration of the authenticated user
     * @return the updated {@link UserResponse}
     * @throws NotFoundException  if no user is found with the given ID (HTTP 404)
     * @throws ForbiddenException if the authenticated user is trying to update their own account (HTTP 403)
     * @throws ConflictException  if the e-mail or registration already belongs to another user (HTTP 409)
     */
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserResponse alterUserData(UUID id, UserRequest request, String actingUsername) {
        User user = repository.findById(id).orElseThrow(() ->
                new NotFoundException("Usuário não foi encontrado!"));

        boolean self = actingUsername != null
                && ((user.getEmail() != null && user.getEmail().equalsIgnoreCase(actingUsername))
                || (user.getRegistration() != null && user.getRegistration().equals(actingUsername)));
        if (self) {
            throw new ForbiddenException("Você não pode editar a própria conta.");
        }

        String email = request.email().trim();
        String registration = request.registration().trim();

        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Já existe um usuário com esse e-mail.");
        }
        if (repository.existsByRegistrationAndIdNot(registration, id)) {
            throw new ConflictException("Já existe um usuário com essa matrícula.");
        }

        user.setName(request.name().trim());
        user.setEmail(email);
        user.setRegistration(registration);
        user.setRole(request.role());

        User updatedUser = repository.save(user);

        return mapper.toResponse(updatedUser);
    }
}
