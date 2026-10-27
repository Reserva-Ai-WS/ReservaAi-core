/**
 * Reservations module.
 * Manages room and device reservations and their approval flow.
 * Publishes events so other modules can react without depending on it directly.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Reservations",
        allowedDependencies = { "identity", "room", "devices", "shared" }
)
package br.com.reservaai.core.reservations;