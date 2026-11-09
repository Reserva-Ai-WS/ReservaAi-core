package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.reservations.ReservationCancelledEvent;
import br.com.reservaai.core.reservations.ReservationCreatedEvent;
import org.springframework.modulith.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Listens to reservation events published by the reservations module
 * and turns them into notifications for the users involved.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Component
class ReservationNotificationListener {

    /**
     * Reacts to a created reservation by notifying the interested users.
     *
     * @param event the event with the created reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationCreatedEvent event) {
        // criar Notification, enviar e-mail etc.
    }

    /**
     * Reacts to a cancelled reservation by notifying the user who made it.
     *
     * @param event the event with the cancelled reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationCancelledEvent event) {
        // Create notification for requesterId
    }
}
