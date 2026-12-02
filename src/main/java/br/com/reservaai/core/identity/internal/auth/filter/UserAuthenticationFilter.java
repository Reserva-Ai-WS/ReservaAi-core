package br.com.reservaai.core.identity.internal.auth.filter;

import br.com.reservaai.core.identity.internal.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.internal.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.internal.auth.service.TokenBlacklist;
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
                userRepository.findByEmailOrRegistration(subject, subject).ifPresent(user -> {
                    UserDetailsImpl userDetails = new UserDetailsImpl(user);
                    Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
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
}
