package br.com.reservaai.core.room;

import java.util.UUID;

/**
 * Extension point that lets other modules veto the removal of a room.
 * <p>
 * Every implementation is consulted before the room is removed and must throw an exception
 * when the removal would break something it owns (for example, active reservations).
 * </p>
 *
 * @since v1.0
 */
public interface RoomRemovalGuard {

    /**
     * Checks whether the room can be removed.
     *
     * @param roomId the ID of the room being removed
     */
    void ensureRoomCanBeRemoved(UUID roomId);
}
