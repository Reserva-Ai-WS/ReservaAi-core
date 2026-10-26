package br.com.reservaai.core.identity.auth.filter;

import br.com.reservaai.core.identity.auth.UserDetailsImpl;
import br.com.reservaai.core.identity.auth.service.JwtTokenService;
import br.com.reservaai.core.identity.user.entity.User;
import br.com.reservaai.core.identity.user.repository.UserRepository;
import com.auth0.jwt.exceptions.JWTVerificationException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
public class UserAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenService jwtTokenService;
    private final UserRepository userRepository;

    /**
     * Creates the filter.
     *
     * @param jwtTokenService the service that validates JWT tokens
     * @param userRepository the user repository
     */
    public UserAuthenticationFilter(JwtTokenService jwtTokenService, UserRepository userRepository) {
        this.jwtTokenService = jwtTokenService;
        this.userRepository = userRepository;
    }

    /**
     * Checks the token, finds the user and saves the authentication
     * in the security context.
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
                String subject = jwtTokenService.getSubjectFromToken(token);
                userRepository.findByEmailOrRegistration(subject, subject).ifPresent(user -> {
                    UserDetailsImpl userDetails = new UserDetailsImpl(user);

                    Authentication authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
            } catch (JWTVerificationException e) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido ou expirado.");
            }
        }

        // Always continue to the next filter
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
