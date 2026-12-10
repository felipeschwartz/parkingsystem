package com.github.felipeschwartz.parkingsystem.model.entity;

import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PlanRateEqualityTest {

    private PlanRate rate(Long id, VehicleType type) {
        return new PlanRate(id, null, type, 1, new BigDecimal("10.00"), BigDecimal.ZERO, true);
    }

    @Test
    void unsavedRatesShouldBeDistinctInASet() {
        Set<PlanRate> rates = new HashSet<>();
        rates.add(rate(null, VehicleType.CAR));
        rates.add(rate(null, VehicleType.MOTORCYCLE));
        rates.add(rate(null, VehicleType.TRUCK));

        assertEquals(3, rates.size());
    }

    @Test
    void anUnsavedRateShouldOnlyEqualItself() {
        PlanRate a = rate(null, VehicleType.CAR);

        assertEquals(a, a);
        assertNotEquals(a, rate(null, VehicleType.CAR));
    }

    @Test
    void savedRatesShouldCompareById() {
        assertEquals(rate(1L, VehicleType.CAR), rate(1L, VehicleType.TRUCK));
        assertNotEquals(rate(1L, VehicleType.CAR), rate(2L, VehicleType.CAR));
    }

    @Test
    void theHashShouldNotChangeWhenTheIdIsAssigned() {
        PlanRate a = rate(null, VehicleType.CAR);
        Set<PlanRate> rates = new HashSet<>(Set.of(a));

        a.setId(5L);

        assertTrue(rates.contains(a));
    }
}
