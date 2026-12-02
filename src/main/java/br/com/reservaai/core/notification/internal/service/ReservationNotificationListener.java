package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.identity.UserApi;
import br.com.reservaai.core.identity.UserSummary;
import br.com.reservaai.core.notification.internal.config.MailProperties;
import br.com.reservaai.core.reservations.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Listens to reservation events published by the reservations module
 * and e-mails the requester about them.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@Slf4j
@Component
@RequiredArgsConstructor
class ReservationNotificationListener {

    private final UserApi userApi;
    private final EmailService emailService;
    private final MailProperties properties;

    /**
     * Reacts to a created reservation. No e-mail is sent for this event yet.
     *
     * @param event the event with the created reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationCreatedEvent event) {
        // criar Notification, enviar e-mail etc.
    }

    /**
     * E-mails the requester that the reservation was cancelled.
     *
     * @param event the event with the cancelled reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationCancelledEvent event) {
        withRequester(event.requesterId(), user -> emailService.send(
                user.email(),
                "Reserva cancelada",
                EmailTemplates.reservationCancelled(user.name(), event.reservationDate(), event.reservationId(),
                        properties.loginUrlFor(event.origin()))));
    }

    /**
     * E-mails the requester that the reservation was pre-approved.
     *
     * @param event the event with the pre-approved reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationPreApprovedBySenai event) {
        withRequester(event.requesterId(), user -> emailService.send(
                user.email(),
                "Reserva Pré-Aprovada",
                EmailTemplates.reservationPreApprovedBySenai(user.name(), event.resource(), event.reservationId(),
                        properties.loginUrlFor(event.origin()))));
    }

    /**
     * E-mails the requester that the reservation was approved.
     *
     * @param event the event with the approved reservation and its requester
     */
    @ApplicationModuleListener
    void on(ReservationApprovedEvent event) {
        withRequester(event.requesterId(), user -> emailService.send(
                user.email(),
                "Reserva aprovada",
                EmailTemplates.reservationApproved(user.name(), event.resource(), event.startAt(), event.endAt(),
                        event.reservationId(), properties.loginUrlFor(event.origin()))));
    }

    /**
     * E-mails the requester that the reservation was rejected.
     *
     * @param event the event with the rejected reservation, its requester and the reason
     */
    @ApplicationModuleListener
    void on(ReservationRejectedEvent event) {
        withRequester(event.requesterId(), user -> emailService.send(
                user.email(),
                "Reserva recusada",
                EmailTemplates.reservationRejected(user.name(), event.resource(), event.startAt(),
                        event.rejectionReason(), event.reservationId(),
                        properties.loginUrlFor(event.origin()))));
    }

    private void withRequester(UUID requesterId, java.util.function.Consumer<UserSummary> action) {
        userApi.findById(requesterId).ifPresentOrElse(action,
                () -> log.warn("Solicitante {} não encontrado; e-mail não enviado.", requesterId));
    }
}
