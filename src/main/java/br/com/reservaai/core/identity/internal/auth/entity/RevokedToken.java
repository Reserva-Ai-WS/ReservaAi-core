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
 * JWT id revoked by logout, kept until the token would expire anyway.
 *
 * @since v1.0
 */
@Entity
@Table(name = "revoked_token")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RevokedToken {

    @Id
    @Column(name = "token_id", nullable = false)
    private String tokenId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
