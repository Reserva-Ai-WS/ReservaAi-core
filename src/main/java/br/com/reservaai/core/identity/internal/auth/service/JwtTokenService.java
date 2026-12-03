package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Service that creates and validates JWT tokens.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@Service
public class JwtTokenService {

    /**
     * How long a session lasts. It is used both as the token expiration and as the cookies' max age,
     * so the two can never get out of sync.
     */
    public static final java.time.Duration SESSION_DURATION = java.time.Duration.ofMinutes(30);

    /** Secret key used to sign the token. */
    private final String secretKey;

    /** Name of who issues the token. */
    private final String issuer;

    /**
     * Creates the service with the signing settings.
     *
     * @param secretKey the secret key used to sign the token ({@code jwt.secret})
     * @param issuer    the name of who issues the token ({@code jwt.issuer})
     */
    public JwtTokenService(@Value("${jwt.secret}") String secretKey, @Value("${jwt.issuer}") String issuer) {
        this.secretKey = secretKey;
        this.issuer = issuer;
    }

    /**
     * Generates a JWT token for the user. The token expires after {@link #SESSION_DURATION} (30 minutes).
     *
     * @param user the authenticated user
     * @return the generated token
     * @throws JWTCreationException if the token cannot be created
     */
    public String generateToken(UserDetailsImpl user) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secretKey);

            return JWT.create()
                    .withIssuer(issuer)
                    .withIssuedAt(Instant.now())
                    .withExpiresAt(Instant.now().plus(SESSION_DURATION))
                    .withSubject(user.getUsername())
                    .withJWTId(UUID.randomUUID().toString())
                    .sign(algorithm);
        } catch (JWTCreationException exception) {
            throw new JWTCreationException("Erro ao gerar token. ", exception);
        }
    }

    /**
     * Validates the token and returns its subject (the user's email).
     *
     * @param token the JWT token
     * @return the subject of the token
     * @throws JWTVerificationException if the token is invalid or expired
     */
    public String getSubjectFromToken(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secretKey);

            return JWT.require(algorithm)
                    .withIssuer(issuer)
                    .build()
                    .verify(token)
                    .getSubject();
        } catch (JWTVerificationException exception) {
            throw new JWTVerificationException("Token inválido ou expirado.");
        }
    }

    /**
     * Validates the token and returns its decoded content.
     *
     * @param token the JWT token
     * @return the decoded token
     * @throws JWTVerificationException if the token is invalid or expired
     */
    public DecodedJWT verify(String token) {
        try {
            return JWT.require(Algorithm.HMAC256(secretKey))
                    .withIssuer(issuer)
                    .build()
                    .verify(token);
        } catch (JWTVerificationException exception) {
            throw new JWTVerificationException("Token inválido ou expirado.");
        }
    }
}
