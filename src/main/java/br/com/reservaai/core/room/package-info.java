/**
 * Room module.
 * Manages the registration and removal of the rooms available for reservation.
 * Other modules must access it only through {@link br.com.reservaai.core.room.RoomApi}.
 *
 * @since v1.0
 * @author Vinícius Gabriel Zick
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Room",
        allowedDependencies = { "shared" }
)
package br.com.reservaai.core.room;