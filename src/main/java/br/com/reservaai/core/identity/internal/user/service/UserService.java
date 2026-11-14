package br.com.reservaai.core.identity.internal.user.service;

import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.mapper.UserMapper;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.AccountMailSender;
import br.com.reservaai.core.shared.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

    /**
     * Finds a user by Username and returns a summarized view of their data.
     *
     * @param username Username address used to look up the user.
     * @return An {@link Optional} containing a {@link UserSummary} with the user's id, name, email and role,
     *         or an empty {@link Optional} if no user is found with the given username.
     */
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
    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findById(UUID id) {
        return repository.findById(id)
                .map(user -> new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole()));
    }

    /**
     * Ids of every user that has the given role.
     *
     * @param role Profile to filter by (e.g. SENAI).
     * @return Ids of the users with that role; empty when there are none.
     */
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
    @Override
    @Transactional(readOnly = true)
    public String findByRole(String username){
        Role role = repository.findRoleByEmailOrRegistration(username)
                .orElseThrow(() -> new UsernameNotFoundException("Nome de usuário não encontrado!"));

        return role.toString();
    }

    /**
     * Registers a new user in the system after validating email and registration uniqueness.
     *
     * @param requestDTO Payload containing user registration details.
     * @return {@link UserResponse} containing details of the saved user.
     */
    @Transactional
    public UserResponse register(UserRequest requestDTO){
        User user = mapper.toEntity(requestDTO);
        String provisionalPassword = user.getPasswordHash();
        user.setPasswordHash(passwordEncoder.encode(provisionalPassword));

        user.setCreatedAt(LocalDateTime.now());

        User userSave  = repository.save(user);

        accountMail.sendAccountCreated(userSave.getName(), userSave.getEmail(),
                userSave.getRegistration(), provisionalPassword);

        return mapper.toResponse(userSave);

    }

    /**
     * Searches users by name, registration number or e-mail.
     * When the term is {@code null} or blank, all users are returned.
     *
     * @param termo the text to look for, ignoring case
     * @return the list of {@link UserResponse} DTOs that match the term
     */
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
    @Transactional
    public void removeUser(String email){
        User usuario = repository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("O usuário que iria ser deletado não foi encontrado"));

        repository.delete(usuario);
    }
}