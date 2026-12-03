package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.ReservationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests of the behaviour methods of the {@link Reservation} entity
 * ({@code isRoom} and {@code cancel}).
 */
class ReservationEntityTest {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private Reservation reservation(ReservationStatus status) {
        return Reservation.builder()
                .requesterId(UUID.randomUUID())
                .roomId(UUID.randomUUID())
                .status(status)
                .endAt(ZonedDateTime.now(ZONE).plusDays(1))
                .quantity(1)
                .build();
    }

    @Test
    @DisplayName("Should be a room reservation when it has a room id")
    void shouldBeRoomReservationWhenItHasRoomId() {

        Reservation reservation = Reservation.builder().roomId(UUID.randomUUID()).build();

        assertTrue(reservation.isRoom());
    }

    @Test
    @DisplayName("Should be a device reservation when it has no room id")
    void shouldBeDeviceReservationWhenItHasNoRoomId() {

        Reservation reservation = Reservation.builder().deviceCategory("TABLET").quantity(2).build();

        assertFalse(reservation.isRoom());
    }

    @Test
    @DisplayName("Should cancel a reservation that is pending SENAI approval")
    void shouldCancelReservationPendingSenai() {

        Reservation reservation = reservation(ReservationStatus.PENDING_SENAI);

        reservation.cancel();

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should cancel a reservation that is pending WEG approval")
    void shouldCancelReservationPendingWeg() {

        Reservation reservation = reservation(ReservationStatus.PENDING_WEG);

        reservation.cancel();

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should not cancel a reservation that was already cancelled")
    void shouldNotCancelReservationAlreadyCancelled() {

        Reservation reservation = reservation(ReservationStatus.CANCELLED);

        assertThrows(IllegalStateException.class, reservation::cancel);
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should not cancel a reservation that was rejected")
    void shouldNotCancelReservationRejected() {

        Reservation reservation = reservation(ReservationStatus.REJECTED);

        assertThrows(IllegalStateException.class, reservation::cancel);
        assertEquals(ReservationStatus.REJECTED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should not cancel a reservation that was already completed")
    void shouldNotCancelReservationCompleted() {

        Reservation reservation = reservation(ReservationStatus.COMPLETED);

        assertThrows(IllegalStateException.class, reservation::cancel);
        assertEquals(ReservationStatus.COMPLETED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should not cancel a reservation from a past day")
    void shouldNotCancelReservationFromPastDay() {

        Reservation reservation = Reservation.builder()
                .requesterId(UUID.randomUUID())
                .roomId(UUID.randomUUID())
                .status(ReservationStatus.APPROVED)
                .endAt(ZonedDateTime.now(ZONE).minusDays(1))
                .quantity(1)
                .build();

        assertThrows(IllegalStateException.class, reservation::cancel);
        assertEquals(ReservationStatus.APPROVED, reservation.getStatus());
    }

    @Test
    @DisplayName("Should cancel a reservation scheduled for today")
    void shouldCancelReservationScheduledForToday() {

        Reservation reservation = Reservation.builder()
                .requesterId(UUID.randomUUID())
                .roomId(UUID.randomUUID())
                .status(ReservationStatus.APPROVED)
                .endAt(ZonedDateTime.now(ZONE).withHour(12).withMinute(0))
                .quantity(1)
                .build();

        reservation.cancel();

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
    }
}
