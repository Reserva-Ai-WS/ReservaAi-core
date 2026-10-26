package br.com.reservaai.core.identity.auth.service;

import br.com.reservaai.core.identity.auth.UserDetailsImpl;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Service that creates and validates JWT tokens.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@Service
public class JwtTokenService {
    /** Secret key used to sign the token. */
    @Value("${jwt.secret}")
    private String secretKey;

    /** Name of who issues the token. */
    @Value("${jwt.issuer}")
    private String issuer;

    /**
     * Generates a JWT token for the user. The token expires in 4 hours.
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
                    .withExpiresAt(Instant.now().plus(4, ChronoUnit.HOURS))
                    .withSubject(user.getUsername())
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
}
