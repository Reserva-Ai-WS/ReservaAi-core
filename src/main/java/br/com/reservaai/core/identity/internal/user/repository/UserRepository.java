package br.com.reservaai.core.identity.internal.user.repository;

import br.com.reservaai.core.identity.internal.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.rds.endpoints.internal.Value;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for User entity management.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailOrRegistration(String email, String registration);

    Optional<User> findByEmail(String email);

    List<User> findByNameContainingIgnoreCaseOrRegistrationContainingIgnoreCaseOrEmailContainingIgnoreCase(String nome, String registration, String email);
}
