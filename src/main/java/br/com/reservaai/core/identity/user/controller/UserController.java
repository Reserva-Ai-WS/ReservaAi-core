package br.com.reservaai.core.identity.user.controller;

import br.com.reservaai.core.identity.user.dto.UserRequest;
import br.com.reservaai.core.identity.user.dto.UserResponse;
import br.com.reservaai.core.identity.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller responsible for managing user REST endpoints.
 * <p>
 * Provides operations to register new users and delete existing users from the system.
 * </p>
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */
@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Users", description = "Endpoints for managing system users")
public class UserController {


    private final UserService service;

    /**
     * Constructs a new UserController with the required dependencies.
     *
     * @param service Service responsible for user business logic.
     */
    public UserController(UserService service){
        this.service = service;
    }


    /**
     * Registers a new user in the system.
     *
     * @param requestDTO Payload containing details for creating a new user.
     * @return {@link ResponseEntity} containing the created {@link UserResponse} and HTTP Location header.
     */
    @Operation(summary = "Register a new user", description = "Creates a new user record in the platform")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User successfully registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "409", description = "Conflict: Email or registration already exists")
    })
    @PostMapping("/cadastro")
    public ResponseEntity<UserResponse> register(@RequestBody @Valid UserRequest requestDTO){
        UserResponse responseDTO = service.register(requestDTO);

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();
        return ResponseEntity.created(uri).body(responseDTO);
    }

    /**
     * Retrieves a list of all registered users in the system.
     *
     * @return {@link ResponseEntity} containing a list of {@link UserResponse} DTOs with HTTP 200 OK.
     */
    @Operation(summary = "List all users", description = "Retrieves a list of all registered users in the platform")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved list of users")
    })
    @GetMapping("/api/fornecedores")
    public ResponseEntity<List<UserResponse>> listarUsuarios(){
        return ResponseEntity.ok(service.listarUsuarios());
    }

    /**
     * Removes a user from the database by their unique identifier.
     *
     * @param id Unique identifier of the user to be removed.
     * @return {@link ResponseEntity} with HTTP 204 No Content status.
     */
    @Operation(summary = "Remove user", description = "Deletes a user from the database by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User successfully removed"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeUser(@PathVariable UUID id){
        service.removeUser(id);
        return ResponseEntity.noContent().build();
    }
}
