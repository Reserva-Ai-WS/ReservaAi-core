package br.com.reservaai.core.identity.user.service;

import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.mapper.UserMapper;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;

    public UserService(UserRepository repository, UserMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public UserResponse register(UserRequest requestDTO){

        User user = mapper.toEntity(requestDTO);

        User userSave  = repository.save(user);

        return mapper.toResponse(userSave);

    }

    @Transactional
    public void removeUser(UUID id){
        User usuario = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("O usuario que iria ser deletado não foi encontrado"));
    }
}