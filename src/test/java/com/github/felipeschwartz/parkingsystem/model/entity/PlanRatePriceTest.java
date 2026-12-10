package com.github.felipeschwartz.parkingsystem.model.entity;

import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlanRatePriceTest {

    private PlanRate rate(String monthly, String discount) {
        return new PlanRate(null, null, VehicleType.values()[0], 1, new BigDecimal(monthly),
                discount == null ? null : new BigDecimal(discount), true);
    }

    @Test
    void priceForShouldApplyTheDiscountToTheWholePeriod() {
        assertEquals(new BigDecimal("270.00"), rate("100.00", "10").priceFor(3));
    }

    @Test
    void priceForShouldTreatAMissingDiscountAsZero() {
        assertEquals(new BigDecimal("300.00"), rate("100.00", null).priceFor(3));
    }

    @Test
    void priceForShouldRoundToCents() {
        assertEquals(new BigDecimal("33.33"), rate("33.333", null).priceFor(1));
    }

    @Test
    void priceForShouldRejectLessThanOneMonth() {
        assertThrows(IllegalArgumentException.class, () -> rate("100.00", null).priceFor(0));
    }
}
