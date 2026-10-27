package br.com.reservaai.core.room.internal.repository;

import br.com.reservaai.core.room.internal.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repository interface for managing {@link Room} persistence operations.
 *
 * @author Luigi Barbieri Lombardo
 * @version 1.0
 */
@Repository
public interface RoomRepository extends JpaRepository<Room, UUID> {
}
