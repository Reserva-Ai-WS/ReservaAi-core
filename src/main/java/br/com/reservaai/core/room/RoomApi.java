package br.com.reservaai.core.room;

import java.util.Collection;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

/**
 * Public API of the room module.
 * It is the only entry point other modules may use to access room data.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
public interface RoomApi {

    /**
     * Finds a room by its ID.
     *
     * @param id the room's ID
     * @return the room summary, or empty if it does not exist
     */
    Optional<RoomSummary> findById(UUID id);

    /**
     * Checks if a room exists.
     *
     * @param id the room's ID
     * @return {@code true} if the room exists
     */
    boolean exists(UUID id);

    /**
     * Lists all rooms.
     *
     * @return the summaries of all registered rooms
     */
    List<RoomSummary> findAll();

    /**
     * Finds several rooms at once, in a single query.
     *
     * @param ids the rooms' IDs
     * @return the summaries of the rooms found; IDs that do not exist are left out
     */
    List<RoomSummary> findAllByIds(Collection<UUID> ids);
}
