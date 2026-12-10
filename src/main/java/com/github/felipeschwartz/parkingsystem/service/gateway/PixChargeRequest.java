package com.github.felipeschwartz.parkingsystem.service.gateway;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * @param idempotencyKey stable per payment (for example {@code payment-12}), so a retry never charges twice
 * @param externalReference our own identifier, echoed back by the provider
 * @param ttl how long the Pix code stays valid
 */
public record PixChargeRequest(
        String idempotencyKey,
        String externalReference,
        BigDecimal amount,
        String description,
        String payerEmail,
        Duration ttl
) {
    public PixChargeRequest {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey is required.");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero.");
        }
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl must be positive.");
        }
    }
}
