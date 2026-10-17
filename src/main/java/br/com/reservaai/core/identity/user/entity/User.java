package br.com.reservaai.core.identity.user.entity;

import br.com.reservaai.core.identity.user.enums.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;
/**
 * Represents the system user entity, mapped to the table.
 * <p>
 * This class stores registration data, access credentials,
 * permission roles, and record creation metadata.
 * </p>
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */
@Entity
@Table(name = "APP_USER")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String resgistration;

    @Column(name = "name",nullable = false)
    private String name;

    @Column(nullable = false,unique = true)
    private String email;

    @Column(name = "password_hash",nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role",nullable = false)
    private Role role;

    @Column(name = "created_at",nullable = false)
    private LocalDateTime createdAt;
}
