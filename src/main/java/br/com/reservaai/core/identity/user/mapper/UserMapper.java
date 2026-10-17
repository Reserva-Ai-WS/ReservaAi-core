package br.com.reservaai.core.identity.user.mapper;

import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {

    public User toEntity(UserRequest request){

        return User.builder()
                .resgistration(request.registration())
                .name(request.name())
                .email(request.email())
                .passwordHash(request.passwordHash())
                .role(request.role())
                .createdAt(request.createdAt())
                .build();
    }

    public UserResponse toResponse(User user){

        return new UserResponse(
                user.getId(),
                user.getResgistration(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }

    public List<UserResponse> toResponseList (List<User> users){

        return users.stream()
                .map(this::toResponse)
                .toList();
    }
}
