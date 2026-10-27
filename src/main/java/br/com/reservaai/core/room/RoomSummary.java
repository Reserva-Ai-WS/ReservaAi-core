package br.com.reservaai.core.room;

import java.util.UUID;

public record RoomSummary(UUID id, int capacity, String location) {
}
