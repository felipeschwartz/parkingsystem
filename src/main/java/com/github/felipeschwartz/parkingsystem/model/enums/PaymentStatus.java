package com.github.felipeschwartz.parkingsystem.model.enums;

import java.util.EnumSet;
import java.util.Set;

public enum PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    CANCELLED,
    REFUNDED;

    /**
     * PENDING -> PAID | FAILED | CANCELLED
     * FAILED  -> PENDING (retry) | CANCELLED
     * PAID    -> REFUNDED
     * CANCELLED and REFUNDED are final.
     */
    public Set<PaymentStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(PAID, FAILED, CANCELLED);
            case FAILED -> EnumSet.of(PENDING, CANCELLED);
            case PAID -> EnumSet.of(REFUNDED);
            case CANCELLED, REFUNDED -> EnumSet.noneOf(PaymentStatus.class);
        };
    }

    public boolean canTransitionTo(PaymentStatus next) {
        return allowedNext().contains(next);
    }
}
