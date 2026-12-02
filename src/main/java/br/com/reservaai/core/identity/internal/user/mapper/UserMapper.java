package br.com.reservaai.core.identity.internal.user.mapper;

import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper component responsible for converting between {@link User} entities
 * and their corresponding Data Transfer Objects ({@link UserRequest}, {@link UserResponse}).
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */
@Component
public class UserMapper {

    /**
     * Converts a {@link UserRequest} DTO into a {@link User} entity.
     * <p>
     * Note: Password hashing and creation timestamps are managed in the service layer.
     * </p>
     *
     * @param request Payload containing user registration data.
     * @return {@link User} entity populated with request data.
     */
    public User toEntity(UserRequest request){

        return User.builder()
                .registration(request.registration().trim())
                .name(request.name().trim())
                .email(request.email().trim())
                .role(request.role())
                .build();
    }

    /**
     * Converts a {@link User} entity into a {@link UserResponse} DTO.
     *
     * @param user The {@link User} entity to convert.
     * @return {@link UserResponse} containing public user attributes.
     */
    public UserResponse toResponse(User user){

        return new UserResponse(
                user.getId(),
                user.getRegistration(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }

    /**
     * Converts a list of {@link User} entities into a list of {@link UserResponse} DTOs.
     *
     * @param users List of {@link User} entities.
     * @return List of mapped {@link UserResponse} DTOs, or an empty list if input is null.
     */
    public List<UserResponse> toResponseList (List<User> users){

        return users.stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Converts a page of {@link User} entities into a page of {@link UserResponse} DTOs,
     * keeping the pagination metadata.
     *
     * @param users Page of {@link User} entities.
     * @return Page of mapped {@link UserResponse} DTOs.
     */
    public Page<UserResponse> toResponsePage(Page<User> users) {
        return users.map(this::toResponse);
    }
}
