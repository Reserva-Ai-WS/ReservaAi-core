package br.com.reservaai.core.reservations.enums;

import java.util.Set;

public enum Status {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELED,
    COMPLETED;

    public static final Set<Status> BLOCKING = Set.of(PENDING, APPROVED);
}
