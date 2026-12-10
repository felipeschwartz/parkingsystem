package com.github.felipeschwartz.parkingsystem.service.gateway;

/** Provider-neutral charge states; each provider adapter maps its own statuses onto these. */
public enum ChargeStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    EXPIRED,
    REFUNDED
}
