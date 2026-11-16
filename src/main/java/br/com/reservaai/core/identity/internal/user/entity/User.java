package br.com.reservaai.core.identity.internal.user.entity;

import br.com.reservaai.core.identity.enums.Role;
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
@Table(name = "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String registration;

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

    /** True while the user still has the provisional password sent by e-mail. */
    @Column(name = "must_change_password", nullable = false, columnDefinition = "boolean not null default false")
    private boolean mustChangePassword;
}
