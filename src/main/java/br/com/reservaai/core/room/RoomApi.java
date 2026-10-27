package br.com.reservaai.core.room;

import java.util.Optional;
import java.util.UUID;

public interface RoomApi {
    Optional<RoomSummary> findById(UUID id);
    boolean exists(UUID id);
}
