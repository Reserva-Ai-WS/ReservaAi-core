package br.com.reservaai.core.room;

import java.util.UUID;

/**
 * Published when a room is removed, so other modules can keep the data that referred to it.
 *
 * @param roomId   the ID of the removed room
 * @param location the location (name) the room had when it was removed
 */
public record RoomRemovedEvent(UUID roomId, String location) {
}
