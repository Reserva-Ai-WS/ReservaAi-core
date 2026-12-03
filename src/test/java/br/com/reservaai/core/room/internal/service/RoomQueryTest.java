package br.com.reservaai.core.room.internal.service;

import br.com.reservaai.core.room.RoomSummary;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.mapper.RoomMapper;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the room query methods of {@link RoomService}
 * ({@code findById}, {@code exists}, {@code findAll} and {@code listAll}).
 */
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class RoomQueryTest {

    @Mock
    private RoomRepository repository;

    @Mock
    private RoomMapper mapper;

    @InjectMocks
    private RoomService service;

    private Room room(UUID id, int capacity, String location) {
        return Room.builder().id(id).capacity(capacity).location(location).build();
    }

    @Test
    @DisplayName("Should return the room summary when the room exists")
    void shouldFindRoomById() {

        UUID id = UUID.randomUUID();

        when(repository.findById(id)).thenReturn(Optional.of(room(id, 20, "Sala de Conectividade")));

        Optional<RoomSummary> result = service.findById(id);

        assertTrue(result.isPresent());
        assertEquals(new RoomSummary(id, 20, "Sala de Conectividade"), result.get());

        verify(repository).findById(id);
    }

    @Test
    @DisplayName("Should return empty when the room does not exist")
    void shouldReturnEmptyWhenRoomDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(repository.findById(id)).thenReturn(Optional.empty());

        assertTrue(service.findById(id).isEmpty());

        verify(repository).findById(id);
    }

    @Test
    @DisplayName("Should return true when the room exists")
    void shouldReturnTrueWhenRoomExists() {

        UUID id = UUID.randomUUID();

        when(repository.existsById(id)).thenReturn(true);

        assertTrue(service.exists(id));

        verify(repository).existsById(id);
    }

    @Test
    @DisplayName("Should return false when the room does not exist")
    void shouldReturnFalseWhenRoomDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(repository.existsById(id)).thenReturn(false);

        assertFalse(service.exists(id));

        verify(repository).existsById(id);
    }

    @Test
    @DisplayName("Should return every room as a summary")
    void shouldFindAllRoomsAsSummaries() {

        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        when(repository.findAll()).thenReturn(List.of(
                room(firstId, 20, "Sala de Conectividade"),
                room(secondId, 10, "Sala de Reunião")
        ));

        List<RoomSummary> result = service.findAll();

        assertEquals(List.of(
                new RoomSummary(firstId, 20, "Sala de Conectividade"),
                new RoomSummary(secondId, 10, "Sala de Reunião")
        ), result);

        verify(repository).findAll();
    }

    @Test
    @DisplayName("Should return an empty list when there are no rooms")
    void shouldReturnEmptyListWhenThereAreNoRooms() {

        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.findAll().isEmpty());
    }

    @Test
    @DisplayName("Should list all rooms mapped to responses")
    void shouldListAllRooms() {

        List<Room> rooms = List.of(mock(Room.class), mock(Room.class));
        List<RoomResponse> responses = List.of(mock(RoomResponse.class), mock(RoomResponse.class));

        when(repository.findAll()).thenReturn(rooms);
        when(mapper.toResponseList(rooms)).thenReturn(responses);

        List<RoomResponse> result = service.listAll();

        assertEquals(2, result.size());
        assertSame(responses, result);

        verify(repository).findAll();
        verify(mapper).toResponseList(rooms);
    }
}
