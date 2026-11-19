package br.com.reservaai.core.identity.internal.auth.config;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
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
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final UserAuthenticationFilter authenticationFilter;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final JwtAccessDeniedHandler accessDeniedHandler;

    /**
     * Endpoints that can be accessed without authentication.
     */
    public static final String [] ENDPOINTS_WITH_AUTHENTICATION_NOT_REQUIRED = {
            "/api/v1/auth/login",
            "/api/v1/auth/first-access",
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
     * Disables CSRF, uses stateless sessions, keeps the login and the API documentation public
     * and restricts each group of endpoints to the roles that may use it:
     * <ul>
     *   <li>ADMIN: user management.</li>
     *   <li>WEG: registers and removes rooms.</li>
     *   <li>WEG and MANAGEMENT: manage devices and review pending reservations.</li>
     *   <li>WEG, MANAGEMENT and SENAI: list rooms and use the reservations.</li>
     * </ul>
     * Answers 401 when no valid token is present and 403 when the role is not allowed.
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
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/first-access",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/forgot-password/verify",
                                "/api/v1/auth/forgot-password/reset").permitAll()
                        .requestMatchers("/swagger-ui", "/swagger-ui/", "/swagger-ui/**", "/v3/api-docs/**",
                                "/swagger-ui.html", "/javadoc/**", "/error").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/logout").authenticated()

                        .requestMatchers("/api/v1/users", "/api/v1/users/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/v1/rooms").hasAnyRole("WEG", "MANAGEMENT", "SENAI")
                        .requestMatchers("/api/v1/rooms/**").hasRole("WEG")

                        .requestMatchers("/api/v1/devices", "/api/v1/devices/**").hasAnyRole("WEG", "MANAGEMENT")

                        .requestMatchers(HttpMethod.GET, "/api/v1/reserves/pending").hasAnyRole("WEG", "MANAGEMENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/reserves/rooms/*/approved").hasRole("WEG")
                        .requestMatchers("/api/v1/reserves", "/api/v1/reserves/**").hasAnyRole("WEG", "MANAGEMENT", "SENAI")

                        .anyRequest().authenticated())
                .headers(header -> header.frameOptions(frame -> frame.sameOrigin()))
                .addFilterBefore(authenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
