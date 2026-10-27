package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.reservations.ReservationCreatedEvent;
import org.springframework.modulith.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class ReservationNotificationListener {

    @ApplicationModuleListener
    void on(ReservationCreatedEvent event) {
        // criar Notification, enviar e-mail etc.
    }
}
