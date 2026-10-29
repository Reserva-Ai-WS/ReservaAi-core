package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.Status;
import jakarta.persistence.*;
import lombok.*;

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

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "room_id")
    private UUID roomId;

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

    @Column(name = "approved_at")
    private ZonedDateTime approvedAt;

    @Column(name = "created_at",nullable = false)
    private ZonedDateTime createdAt;

    @Column(name = "updated_at")
    private ZonedDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    public boolean isRoom() {
        return roomId != null;
    }

    public void approve(UUID approverId) {
        requireStatus(Status.PENDING);
        this.status = Status.APPROVED;
        this.approvedBy = approverId;
        this.approvedAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    public void reject(UUID approverId) {
        requireStatus(Status.PENDING);
        this.status = Status.REJECTED;
        this.approvedBy = approverId;
        this.approvedAt = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));;
    }

    public void cancel() {
        if (status != Status.PENDING && status != Status.APPROVED) {
            throw new IllegalStateException("Only PENDING or APPROVED reservations can be canceled");
        }
        this.status = Status.CANCELED;
    }

    private void requireStatus(Status expected) {
        if (status != expected) {
            throw new IllegalStateException("Reservation must be " + expected + " but is " + status);
        }
    }
}
