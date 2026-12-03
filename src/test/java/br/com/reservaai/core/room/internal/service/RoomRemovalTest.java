package br.com.reservaai.core.room.internal.service;

import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.mapper.RoomMapper;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import br.com.reservaai.core.room.RoomRemovalGuard;
import br.com.reservaai.core.room.RoomRemovedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class RoomRemovalTest {

    @Mock
    private RoomRepository repository;

    @Mock
    private RoomMapper mapper;

    @Spy
    private List<RoomRemovalGuard> removalGuards = new ArrayList<>();

    @Mock
    private ApplicationEventPublisher events;

    @InjectMocks
    private RoomService service;

    @Test
    @DisplayName("Should delete the room when it exists")
    void shouldRemoveRoomWhenItExists() {

        UUID id = UUID.randomUUID();
        Room room = Room.builder().id(id).capacity(20).location("Sala A").build();

        when(repository.findById(id)).thenReturn(Optional.of(room));

        service.removeRoom(id);

        verify(repository).findById(id);
        verify(repository).delete(room);
        verify(events).publishEvent(new RoomRemovedEvent(id, "Sala A"));
    }

    @Test
    @DisplayName("Should throw exception when the room to remove does not exist")
    void shouldThrowExceptionWhenRoomDoesNotExist() {

        UUID id = UUID.randomUUID();

        when(repository.findById(id)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.removeRoom(id)
        );

        assertEquals(
                "A sala que iria ser deletada não foi encontrada",
                exception.getMessage()
        );

        verify(repository).findById(id);
        verify(repository, never()).delete(any(Room.class));
        verify(repository, never()).deleteById(any(UUID.class));
    }
}