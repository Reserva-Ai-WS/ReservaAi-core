package br.com.reservaai.core.identity.internal.user.controller;

import br.com.reservaai.core.identity.internal.user.dto.UserRequest;
import br.com.reservaai.core.identity.internal.user.dto.UserResponse;
import br.com.reservaai.core.identity.internal.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST controller responsible for managing user endpoints.
 *
 * <p>Provides operations to register new users, retrieve registered users,
 * and delete existing users from the system.</p>
 *
 * @since v1.0
 * @author Luigi Barbieri Lombardo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Endpoints for managing system users")
public class UserController {

    private final UserService service;

    /**
     * Registers a new user in the system.
     *
     * @param requestDTO the payload containing the user details
     * @return the created user and the HTTP Location header
     */
    @Operation(
            summary = "Register a new user",
            description = "Creates a new user record in the platform."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "User successfully registered"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "409", description = "Email or registration already exists")
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @RequestBody @Valid UserRequest requestDTO) {

        UserResponse responseDTO = service.register(requestDTO);

        URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(responseDTO.id())
                .toUri();

        return ResponseEntity.created(uri).body(responseDTO);
    }

    /**
     * Retrieves all registered users.
     *
     * @return the list of registered users
     */
    @Operation(
            summary = "List all users",
            description = "Retrieves all registered users from the platform."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Users successfully retrieved")
    })
    @GetMapping
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(service.listUsers());
    }

    /**
     * Removes a user from the system by their unique identifier.
     *
     * @param email the unique identifier of the user to remove
     * @return an HTTP 204 No Content response
     */
    @Operation(
            summary = "Remove a user",
            description = "Deletes a user from the system by their unique identifier."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "User successfully removed"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    @DeleteMapping("/{email}")
    public ResponseEntity<Void> removeUser(
            Authentication authentication,
            @Parameter(
                    description = "E-mail of the user to be removed",
                    example = "maria.silva@weg.net",
                    required = true
            )
            @PathVariable String email) {
        service.removeUser(email, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Searches users by name, registration number or e-mail.
     *
     * @param termo the text to look for; when empty, all users are returned
     * @return the list of users that match the term
     */
    @Operation(
            summary = "Search for users",
            description = "It allows you to search for users by name, registration number, or email address. " +
                    "If no term is specified, it returns all users."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Search completed successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthenticated user"),
            @ApiResponse(responseCode = "403", description = "Access permitted only to administrators"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    @GetMapping("/busca")
    public ResponseEntity<List<UserResponse>> searchUsers(
            @Parameter(
                    description = "Text to look for in the name, registration number or e-mail. When empty, all users are returned",
                    example = "maria"
            )
            @RequestParam(required = false) String termo){
        return ResponseEntity.ok(service.searchUsers(termo));
    }
}