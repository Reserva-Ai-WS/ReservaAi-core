package br.com.reservaai.core.identity.internal.auth.filter;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.auth.service.TokenBlacklist;
import br.com.reservaai.core.identity.internal.user.entity.User;
import br.com.reservaai.core.identity.internal.user.repository.UserRepository;
import br.com.reservaai.core.shared.ErrorResponses;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Filter that reads the JWT token from each request
 * and authenticates the user.
 *
 * @since v1.0
 * @author Vinícius gabriel Zick
 */
@Component
@RequiredArgsConstructor
public class UserAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final UserRepository userRepository;
    private final TokenBlacklist blacklist;

    /**
     * Checks the token, finds the user and saves the authentication
     * in the security context. A token that cannot be verified answers
     * 401 right away and stops the chain, so the request never reaches
     * the endpoints without authentication.
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @param filterChain the filter chain
     * @throws ServletException if a servlet error happens
     * @throws IOException if an input or output error happens
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = recoveryToken(request);

        if (token != null) {
            try {
                DecodedJWT decoded = jwtTokenService.verify(token);

                if (blacklist.isRevoked(decoded.getId())) {
                    ErrorResponses.write(response, HttpStatus.UNAUTHORIZED, "Não autorizado!",
                            "Sessão encerrada. Faça login novamente.", request.getRequestURI());
                    return;
                }

                String subject = decoded.getSubject();
                var user = userRepository.findByEmailOrRegistration(subject, subject);

                if (user.isPresent() && emitidoAntesDaTrocaDeSenha(decoded, user.get())) {
                    ErrorResponses.write(response, HttpStatus.UNAUTHORIZED, "Não autorizado!",
                            "Sua senha foi alterada. Faça login novamente.", request.getRequestURI());
                    return;
                }

                user.ifPresent(found -> {
                    UserDetailsImpl userDetails = new UserDetailsImpl(found);
                    Authentication authentication = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
            } catch (JWTVerificationException e) {
                ErrorResponses.write(response, HttpStatus.UNAUTHORIZED, "Não autorizado!",
                        "Sua sessão expirou. Faça login novamente.", request.getRequestURI());
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Gets the token from the "Authorization" header.
     *
     * @param request the HTTP request
     * @return the token without the "Bearer " prefix, or null if it is missing
     */
    private String recoveryToken(HttpServletRequest request) {
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader != null && authorizationHeader.toLowerCase().startsWith("bearer ")) {
            return authorizationHeader.substring(7).trim();
        }
        return null;
    }

    /**
     * Tells whether the token was issued before the user's last password change.
     * The comparison is made in whole seconds, because the JWT stores its issue date without
     * milliseconds; without it, the token issued right after the change would also be refused.
     *
     * @param decoded the verified token
     * @param user    the owner of the token
     * @return {@code true} if the token is older than the last password change and must be refused
     */
    private boolean emitidoAntesDaTrocaDeSenha(DecodedJWT decoded, User user) {
        Instant trocadaEm = user.getPasswordChangedAt();
        Instant emitidoEm = decoded.getIssuedAtAsInstant();
        return trocadaEm != null && emitidoEm != null
                && emitidoEm.isBefore(trocadaEm.truncatedTo(ChronoUnit.SECONDS));
    }
}
