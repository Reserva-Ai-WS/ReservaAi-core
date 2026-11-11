package br.com.reservaai.core.identity.internal.auth.service;

import br.com.reservaai.core.identity.enums.Role;
import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.user.entity.User;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests of {@link JwtTokenService}: token generation and subject extraction.
 * The secret and the issuer are injected by reflection, so no Spring context is needed.
 */
class JwtTokenServiceTest {

    private static final String SECRET = "segredo-de-teste-do-jwt";
    private static final String ISSUER = "reserva-ai-api-test";
    private static final String EMAIL = "ana@senai.com.br";

    private JwtTokenService service;
    private UserDetailsImpl userDetails;

    @BeforeEach
    void setUp() {
        service = new JwtTokenService();
        ReflectionTestUtils.setField(service, "secretKey", SECRET);
        ReflectionTestUtils.setField(service, "issuer", ISSUER);

        userDetails = new UserDetailsImpl(User.builder()
                .id(UUID.randomUUID())
                .registration("SNI001")
                .name("Ana Docente")
                .email(EMAIL)
                .passwordHash("hash")
                .role(Role.SENAI)
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Test
    @DisplayName("Should generate a signed token that carries the e-mail of the user as subject")
    void shouldGenerateTokenWithTheUserEmailAsSubject() {

        String token = service.generateToken(userDetails);

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length, "A JWT has header, payload and signature");
        assertEquals(EMAIL, service.getSubjectFromToken(token));
    }

    @Test
    @DisplayName("Should generate a token with the configured issuer that expires in 30 minutes")
    void shouldGenerateTokenWithIssuerAndThirtyMinutesOfValidity() {

        DecodedJWT jwt = JWT.decode(service.generateToken(userDetails));

        assertEquals(ISSUER, jwt.getIssuer());

        long validityInMillis = jwt.getExpiresAt().getTime() - jwt.getIssuedAt().getTime();
        assertTrue(Math.abs(validityInMillis - 30 * 60 * 1000L) <= 1000,
                "The token must be valid for 30 minutes, but was " + validityInMillis + " ms");
    }

    @Test
    @DisplayName("Should throw exception when the token was signed with another secret")
    void shouldThrowExceptionWhenTokenHasAnotherSignature() {

        String forged = JWT.create()
                .withIssuer(ISSUER)
                .withSubject(EMAIL)
                .withExpiresAt(Instant.now().plusSeconds(60))
                .sign(Algorithm.HMAC256("outro-segredo"));

        JWTVerificationException exception = assertThrows(
                JWTVerificationException.class,
                () -> service.getSubjectFromToken(forged)
        );

        assertEquals("Token inválido ou expirado.", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw exception when the token has another issuer")
    void shouldThrowExceptionWhenTokenHasAnotherIssuer() {

        String token = JWT.create()
                .withIssuer("outro-emissor")
                .withSubject(EMAIL)
                .withExpiresAt(Instant.now().plusSeconds(60))
                .sign(Algorithm.HMAC256(SECRET));

        assertThrows(JWTVerificationException.class, () -> service.getSubjectFromToken(token));
    }

    @Test
    @DisplayName("Should throw exception when the token is expired")
    void shouldThrowExceptionWhenTokenIsExpired() {

        String expired = JWT.create()
                .withIssuer(ISSUER)
                .withSubject(EMAIL)
                .withExpiresAt(Instant.now().minusSeconds(60))
                .sign(Algorithm.HMAC256(SECRET));

        JWTVerificationException exception = assertThrows(
                JWTVerificationException.class,
                () -> service.getSubjectFromToken(expired)
        );

        assertEquals("Token inválido ou expirado.", exception.getMessage());
    }

    @Test
    @DisplayName("Should throw exception when the token is malformed")
    void shouldThrowExceptionWhenTokenIsMalformed() {

        assertThrows(JWTVerificationException.class, () -> service.getSubjectFromToken("isso.nao-e-um-jwt"));
    }
}
