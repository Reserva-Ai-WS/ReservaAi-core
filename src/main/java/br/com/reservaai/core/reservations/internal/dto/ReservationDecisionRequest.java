package br.com.reservaai.core.reservations.internal.dto;

import br.com.reservaai.core.reservations.enums.ApprovalStage;
import br.com.reservaai.core.reservations.enums.Decision;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationDecisionRequest {
    @NotNull
    private ApprovalStage stage;

    @NotNull
    private Decision decision;
}
