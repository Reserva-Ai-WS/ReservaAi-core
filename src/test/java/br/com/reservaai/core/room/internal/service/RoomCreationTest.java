package br.com.reservaai.core.room.internal.service;

import br.com.reservaai.core.room.internal.dto.RoomRequest;
import br.com.reservaai.core.room.internal.dto.RoomResponse;
import br.com.reservaai.core.room.internal.entity.Room;
import br.com.reservaai.core.room.internal.mapper.RoomMapper;
import br.com.reservaai.core.room.internal.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class RoomCreationTest {

    @Mock
    private RoomRepository repository;

    @Mock
    private RoomMapper mapper;

    @InjectMocks
    private RoomService service;

    private RoomRequest request;

    @BeforeEach
    void setUp() {
        request = new RoomRequest(30, "Bloco A - Sala 101");
    }

    @Test
    @DisplayName("Should save the room and return the response")
    void shouldRegisterRoom() {

        Room room = Room.builder()
                .capacity(30)
                .location("Bloco A - Sala 101")
                .build();

        RoomResponse response = mock(RoomResponse.class);

        when(mapper.toEntity(request)).thenReturn(room);
        when(repository.save(room)).thenReturn(room);
        when(mapper.toResponse(room)).thenReturn(response);

        RoomResponse result = service.register(request);

        assertSame(response, result);

        ArgumentCaptor<Room> captor = ArgumentCaptor.forClass(Room.class);
        verify(repository).save(captor.capture());
        assertEquals(30, captor.getValue().getCapacity());
        assertEquals("Bloco A - Sala 101", captor.getValue().getLocation());

        verify(mapper).toEntity(request);
        verify(mapper).toResponse(room);
    }

    @Test
    @DisplayName("Should map the saved entity, not the one before saving")
    void shouldMapTheSavedEntity() {

        Room unsaved = Room.builder().capacity(30).location("Bloco A").build();
        Room saved = mock(Room.class);
        RoomResponse response = mock(RoomResponse.class);

        when(mapper.toEntity(request)).thenReturn(unsaved);
        when(repository.save(unsaved)).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(response);

        RoomResponse result = service.register(request);

        assertSame(response, result);

        verify(mapper).toResponse(saved);
        verify(mapper, never()).toResponse(unsaved);
    }

    @Test
    @DisplayName("Should propagate exception and not map response when saving fails")
    void shouldPropagateExceptionWhenSaveFails() {

        Room room = Room.builder().capacity(30).location("Bloco A").build();

        when(mapper.toEntity(request)).thenReturn(room);
        when(repository.save(room))
                .thenThrow(new DataIntegrityViolationException("sala duplicada"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.register(request)
        );

        verify(repository).save(room);
        verify(mapper, never()).toResponse(any(Room.class));
    }
}
