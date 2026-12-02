package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Represents a reservation of a room or a group of devices, mapped to the {@code reservation} table.
 * <p>
 * This class stores the requester, the reserved resource, the reserved period,
 * the approval data, the current status, and record creation and update metadata.
 * </p>
 *
 * @author Vinícius Gabriel Zick
 * @version 1.0
 */
@Entity
@Table(name = "reservation")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "requester_id",nullable = false)
    private UUID requesterId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(name = "room_id")
    private UUID roomId;

    /**
     * Name (location) of the room at the time of the reservation, kept as a snapshot so room
     * reservations still show a name after the room is removed.
     */
    @Column(name = "room_name")
    private String roomName;

    @Column(name = "device_category")
    private String deviceCategory;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "start_at",nullable = false)
    private ZonedDateTime startAt;

    @Column(name = "end_at",nullable = false)
    private ZonedDateTime endAt;

    @Column(nullable = false)
    private String purpose;

    @Column(name = "created_at",nullable = false)
    private ZonedDateTime createdAt;

    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    /** Fills the creation timestamp (America/Sao_Paulo) before the reservation is first persisted. */
    @PrePersist
    void onCreate() {
        createdAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    /** Fills the update timestamp (America/Sao_Paulo) before the reservation is updated. */
    @PreUpdate
    void onUpdate() {
        updatedAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    /**
     * Tells whether this reservation is for a room.
     *
     * @return {@code true} if the reservation has a room, {@code false} if it is for devices
     */
    public boolean isRoom() {
        return roomId != null;
    }

    /**
     * Cancels the reservation.
     *
     * @throws IllegalStateException if the reservation is neither PENDING nor APPROVED, or is from a past day
     */
    public void cancel() {
        boolean cancellable = status == ReservationStatus.PENDING_SENAI
                || status == ReservationStatus.PENDING_WEG
                || status == ReservationStatus.APPROVED;
        if (!cancellable) {
            throw new IllegalStateException("Só é possível cancelar reservas pendentes ou aprovadas.");
        }

        if (endAt != null && endAt.withZoneSameInstant(ZONE).toLocalDate().isBefore(LocalDate.now(ZONE))) {
            throw new IllegalStateException("Não é possível cancelar reservas de dias que já passaram.");
        }

        this.status = ReservationStatus.CANCELLED;
    }

    /**
     * Makes sure the reservation is in the expected status.
     *
     * @param expected the status the reservation must have
     * @throws IllegalStateException if the current status is different from the expected one
     */
    private void requireStatus(ReservationStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("A reserva deveria estar " + expected + ", mas está " + status);
        }
    }
}
