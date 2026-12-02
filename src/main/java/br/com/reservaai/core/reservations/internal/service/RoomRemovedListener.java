package br.com.reservaai.core.reservations.internal.service;

import br.com.reservaai.core.reservations.internal.repository.ReservationRepository;
import br.com.reservaai.core.room.RoomRemovedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps the name of a room in its reservations when the room is removed.
 * Runs in the same transaction as the removal, so the snapshot never stays behind if it fails.
 *
 * @since v1.0
 */
@Component
@RequiredArgsConstructor
class RoomRemovedListener {

    private final ReservationRepository repository;

    /**
     * Copies the room location to the reservations that still reference the removed room.
     *
     * @param event the event with the ID and the location of the removed room
     */
    @EventListener
    @Transactional
    void on(RoomRemovedEvent event) {
        repository.snapshotRoomName(event.roomId(), event.location());
    }
}
