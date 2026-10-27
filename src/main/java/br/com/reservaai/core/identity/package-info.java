/**
 * Identity module.
 * Manages users, authentication and JWT token handling.
 * Other modules must access user data only through {@link br.com.reservaai.core.identity.UserApi}.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Identity",
        allowedDependencies = { "shared" }
)
package br.com.reservaai.core.identity;