/**
 * Notification module.
 * Listens to events published by other modules and notifies the users involved by e-mail.
 * Exposes no public API: all classes are internal.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Notification",
        allowedDependencies = { "reservations", "identity", "shared" }
)
package br.com.reservaai.core.notification;
