package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "reservation_decision")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationDecision {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_stage", nullable = false)
    private ApprovalStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_decision", nullable = false)
    private Decision decision;

    @Column(name = "decided_by", nullable = false)
    private UUID decidedBy;

    @Column(name = "decided_at", nullable = false)
    private ZonedDateTime decidedAt;
}
