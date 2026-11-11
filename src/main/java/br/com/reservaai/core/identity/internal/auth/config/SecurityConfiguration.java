package br.com.reservaai.core.identity.internal.auth.config;

import br.com.reservaai.core.identity.internal.auth.filter.UserAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Security settings for the application.
 * Defines which endpoints are public, how passwords are encrypted
 * and where the JWT filter runs.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final UserAuthenticationFilter authenticationFilter;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;

    /**
     * Endpoints that can be accessed without authentication.
     */
    public static final String [] ENDPOINTS_WITH_AUTHENTICATION_NOT_REQUIRED = {
            "/api/v1/auth/login",
            "/error"
    };

    /**
     * Provides the authentication manager used to check the user's credentials.
     *
     * @param authenticationConfiguration the Spring authentication configuration
     * @return the authentication manager
     * @throws Exception if the manager cannot be created
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    /**
     * Provides the password encoder (BCrypt).
     *
     * @return the password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Configures the security rules for HTTP requests.
     * Disables CSRF, uses stateless sessions, allows public endpoints,
     * answers 401 when no valid token is present and requires authentication
     * for all other requests.
     *
     * @param httpSecurity the HTTP security object
     * @return the configured security filter chain
     * @throws Exception if the configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity.csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(authenticationEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/reset-password").permitAll()
                        .requestMatchers("/swagger-ui",  "/swagger-ui/", "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html", "/javadoc/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers("/swagger-ui",  "/swagger-ui/", "/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html", "/javadoc/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .headers(header -> header.frameOptions(frame -> frame.sameOrigin()))
                .addFilterBefore(authenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
