package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.reservations.ReservationCancelledEvent;
import br.com.reservaai.core.reservations.ReservationCreatedEvent;
import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class ReservationNotificationListener {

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
