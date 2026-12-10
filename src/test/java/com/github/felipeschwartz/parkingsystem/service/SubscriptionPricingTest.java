package com.github.felipeschwartz.parkingsystem.service;

import com.github.felipeschwartz.parkingsystem.model.entity.Plan;
import com.github.felipeschwartz.parkingsystem.model.entity.PlanRate;
import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import com.github.felipeschwartz.parkingsystem.repository.PlanRateRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SubscriptionPricingTest {

    private static final VehicleType TYPE = VehicleType.values()[0];

    private final PlanRateRepository rates = mock(PlanRateRepository.class);
    private final SubscriptionPricing pricing = new SubscriptionPricing(rates);
    private final Plan plan = new Plan(1L, "Gold");

    private PlanRate rate(int months, String monthly, String discount) {
        return new PlanRate(null, plan, TYPE, months, new BigDecimal(monthly), new BigDecimal(discount), true);
    }

    @Test
    void billedMonthsShouldRoundPartialMonthsUpWithAMinimumOfOne() {
        assertEquals(1, SubscriptionPricing.billedMonths(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1)));
        assertEquals(1, SubscriptionPricing.billedMonths(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 20)));
        assertEquals(1, SubscriptionPricing.billedMonths(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1)));
        assertEquals(2, SubscriptionPricing.billedMonths(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 2)));
        assertEquals(12, SubscriptionPricing.billedMonths(LocalDate.of(2027, 1, 1), LocalDate.of(2028, 1, 1)));
    }

    @Test
    void quoteShouldMultiplyTheMonthlyPriceByTheBilledMonths() {
        when(rates.findByPlanIdAndVehicleTypeAndActiveTrue(1L, TYPE)).thenReturn(List.of(rate(1, "100.00", "0")));

        BigDecimal total = pricing.quote(plan, TYPE, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 1));

        assertEquals(new BigDecimal("200.00"), total);
    }

    @Test
    void quoteShouldUseTheLongestTierTheTermReaches() {
        when(rates.findByPlanIdAndVehicleTypeAndActiveTrue(1L, TYPE))
                .thenReturn(List.of(rate(1, "100.00", "0"), rate(6, "100.00", "10"), rate(12, "100.00", "20")));

        // 7 months reaches the 6-month tier (10% off), not the 12-month one
        BigDecimal total = pricing.quote(plan, TYPE, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 8, 1));

        assertEquals(new BigDecimal("630.00"), total);
    }

    @Test
    void quoteShouldFailWhenNoRateFitsTheTerm() {
        when(rates.findByPlanIdAndVehicleTypeAndActiveTrue(1L, TYPE)).thenReturn(List.of(rate(12, "100.00", "20")));

        assertThrows(IllegalStateException.class,
                () -> pricing.quote(plan, TYPE, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 3, 1)));
    }

    @Test
    void quoteShouldRequireAnEndDate() {
        assertThrows(IllegalArgumentException.class, () -> pricing.quote(plan, TYPE, LocalDate.of(2027, 1, 1), null));
    }
}
