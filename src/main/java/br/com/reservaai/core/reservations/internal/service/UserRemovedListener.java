package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.identity.UserRemovedEvent;
import br.com.reservaai.core.reservations.internal.repository.ReservationDecisionRepository;
import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Removes the reservations of a user when the user is removed (RN-45).
 * Runs in the same transaction as the removal, so nothing stays behind if it fails.
 *
 * @since v1.0
 */
@Component
@RequiredArgsConstructor
class UserRemovedListener {

    private final ReservationRepository repository;
    private final ReservationDecisionRepository decisionRepository;

    /**
     * Deletes the decisions and the reservations made by the removed user.
     *
     * @param event the event with the ID of the removed user
     */
    @EventListener
    @Transactional
    void on(UserRemovedEvent event) {
        decisionRepository.deleteByRequester(event.userId());
        repository.deleteByRequester(event.userId());
    }
}
