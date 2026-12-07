package br.com.reservaai.core.identity.internal.auth.config;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import br.com.reservaai.core.identity.internal.auth.filter.UserAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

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
@EnableConfigurationProperties({LoginProperties.class, CorsProperties.class})
@RequiredArgsConstructor
public class SecurityConfiguration {

    private final UserAuthenticationFilter authenticationFilter;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final JwtAccessDeniedHandler accessDeniedHandler;
    private final CorsProperties corsProperties;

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
     * Allows the browser to call the API only from the configured front-end origins
     * ({@code security.cors.allowed-origins}), sending cookies and the usual headers.
     *
     * @return the CORS configuration applied to every path
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsProperties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-App-Origin", "X-Request-Id"));
        configuration.setExposedHeaders(List.of("Retry-After", "X-Request-Id"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Configures the security rules for HTTP requests.
     * Disables CSRF, uses stateless sessions, keeps the login, the API documentation and the health check public
     * and restricts each group of endpoints to the roles that may use it:
     * <ul>
     *   <li>ADMIN: user management.</li>
     *   <li>WEG: registers and removes rooms.</li>
     *   <li>WEG and MANAGEMENT: manage devices and review pending reservations.</li>
     *   <li>WEG, MANAGEMENT and SENAI: list rooms and use the reservations.</li>
     * </ul>
     * Answers 401 when no valid token is present and 403 when the role is not allowed.
     * Applies the CORS rules of {@link #corsConfigurationSource()} and sends HSTS on HTTPS responses.
     *
     * @param httpSecurity the HTTP security object
     * @return the configured security filter chain
     * @throws Exception if the configuration fails
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity.csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/first-access",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/forgot-password/verify",
                                "/api/v1/auth/forgot-password/reset").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/error").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/logout").authenticated()

                        .requestMatchers("/api/v1/users", "/api/v1/users/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/v1/rooms").hasAnyRole("WEG", "MANAGEMENT", "SENAI")
                        .requestMatchers("/api/v1/rooms/**").hasRole("WEG")

                        .requestMatchers("/api/v1/devices", "/api/v1/devices/**").hasAnyRole("WEG", "MANAGEMENT")

                        .requestMatchers(HttpMethod.GET, "/api/v1/reserves/pending").hasAnyRole("WEG", "MANAGEMENT")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/reserves/rooms/*/approved").hasRole("WEG")
                        .requestMatchers("/api/v1/reserves", "/api/v1/reserves/**").hasAnyRole("WEG", "MANAGEMENT", "SENAI")

                        .anyRequest().authenticated())
                .headers(header -> header
                        .frameOptions(frame -> frame.sameOrigin())
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000)))
                .addFilterBefore(authenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
