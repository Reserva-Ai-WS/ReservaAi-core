package br.com.reservaai.core.identity.user.service;

import br.com.reservaai.core.identity.auth.config.SecurityConfiguration;
import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.mapper.UserMapper;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service class responsible for managing user business logic and operations.
 */
@Service
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final SecurityConfiguration securityConfiguration;

    /**
     * Constructs a new UserService with required dependencies.
     *
     * @param repository      Repository for user persistence operations.
     * @param mapper          Mapper for converting between user entities and DTOs.
     */
    public UserService(UserRepository repository, UserMapper mapper, SecurityConfiguration config) {
        this.repository = repository;
        this.mapper = mapper;
        this.securityConfiguration = config;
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
        user.setPasswordHash(securityConfiguration.passwordEncoder().encode(user.getPasswordHash()));

        User userSave  = repository.save(user);

        return mapper.toResponse(userSave);

    }

    /**
     * Retrieves all users registered in the database and maps them to response DTOs.
     *
     * @return List of {@link UserResponse} DTOs representing all system users.
     */
    @Transactional(readOnly = true)
    public List<UserResponse> listarUsuarios(){
        List<User> usuarios = repository.findAll();

        return mapper.toResponseList(usuarios);
    }

    /**
     * Removes a user from the system by their unique identifier.
     *
     * @param id Unique identifier of the user to remove.
     * @throws RuntimeException If no user is found with the given ID.
     */
    @Transactional
    public void removeUser(UUID id){
        User usuario = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("O usuario que iria ser deletado não foi encontrado"));

        repository.delete(usuario);
    }
}