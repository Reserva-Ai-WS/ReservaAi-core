package br.com.reservaai.core.identity.internal.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Six-digit code sent by e-mail to recover a forgotten password.
 *
 * @since v1.0
 */
@Entity
@Table(name = "password_reset_code")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetCode {

    @Id
    @Column(name = "account_key", nullable = false)
    private String accountKey;

    @Column(nullable = false, length = 6)
    private String code;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;
}
