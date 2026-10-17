package br.com.reservaai.core.identity.user.repository;

import br.com.reservaai.core.identity.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for User entity management.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailOrRegistration(String email, String registration);

}
