package br.com.reservaai.core.reservations.internal.entity;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Represents an approval or rejection decision made for a reservation,
 * mapped to the {@code reservation_decision} table.
 * <p>
 * This class stores the associated reservation, the approval stage,
 * the decision made, the identifier of the user responsible for the decision,
 * and the timestamp at which the decision was recorded.
 * </p>
 *
 * @author Enzo Venturi
 * @version v1.0
 */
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

    @Column(name = "rejection_reason",
            columnDefinition = "TEXT")
    private String rejectionReason;

}
