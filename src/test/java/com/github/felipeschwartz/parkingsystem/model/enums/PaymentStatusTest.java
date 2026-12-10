package com.github.felipeschwartz.parkingsystem.model.enums;

import org.junit.jupiter.api.Test;

import static com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class PaymentStatusTest {

    @Test
    void pendingCanBePaidFailedOrCancelled() {
        assertTrue(PENDING.canTransitionTo(PAID));
        assertTrue(PENDING.canTransitionTo(FAILED));
        assertTrue(PENDING.canTransitionTo(CANCELLED));
        assertFalse(PENDING.canTransitionTo(REFUNDED));
    }

    @Test
    void failedCanRetryOrBeCancelled() {
        assertTrue(FAILED.canTransitionTo(PENDING));
        assertTrue(FAILED.canTransitionTo(CANCELLED));
        assertFalse(FAILED.canTransitionTo(PAID));
    }

    @Test
    void paidCanOnlyBeRefunded() {
        assertTrue(PAID.canTransitionTo(REFUNDED));
        assertFalse(PAID.canTransitionTo(PENDING));
        assertFalse(PAID.canTransitionTo(CANCELLED));
    }

    @Test
    void cancelledAndRefundedAreFinal() {
        for (PaymentStatus next : PaymentStatus.values()) {
            assertFalse(CANCELLED.canTransitionTo(next));
            assertFalse(REFUNDED.canTransitionTo(next));
        }
    }
}
