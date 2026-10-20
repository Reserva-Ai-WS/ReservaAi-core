package br.com.reservaai.core.room;

import br.com.reservaai.core.room.entity.Room;
import br.com.reservaai.core.room.mapper.RoomMapper;
import br.com.reservaai.core.room.repository.RoomRepository;
import br.com.reservaai.core.room.service.RoomService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;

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

    @InjectMocks
    private RoomService service;

    @Test
    @DisplayName("Should delete the room when it exists")
    void shouldRemoveRoomWhenItExists() {

        UUID id = UUID.randomUUID();
        Room room = mock(Room.class);

        when(repository.findById(id)).thenReturn(Optional.of(room));

        service.removeRoom(id);

        verify(repository).findById(id);
        verify(repository).delete(room);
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