package br.com.reservaai.core.identity.user.controller;

import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UserController {

    private final UserService service;

    public UserController(UserService service){
        this.service = service;
    }

    @PostMapping("/api/fornecedores")
    public ResponseEntity<UserResponse> register(@RequestBody @Valid UserRequest requestDTO){
        UserResponse responseDTO = service.register(requestDTO);

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();
        return ResponseEntity.created(uri).body(responseDTO);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeUser(@PathVariable UUID id){
        service.removeUser(id);
        return ResponseEntity.noContent().build();
    }
}
