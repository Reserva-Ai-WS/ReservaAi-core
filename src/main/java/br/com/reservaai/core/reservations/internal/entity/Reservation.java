package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.Status;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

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

    @Column(nullable = false)
    private Status status;

    @Column(name = "start_at",nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at",nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false)
    private String purpose;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "created_at",nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
