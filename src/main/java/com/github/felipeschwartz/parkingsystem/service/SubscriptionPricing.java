package com.github.felipeschwartz.parkingsystem.service;

import com.github.felipeschwartz.parkingsystem.model.entity.Plan;
import com.github.felipeschwartz.parkingsystem.model.entity.PlanRate;
import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import com.github.felipeschwartz.parkingsystem.repository.PlanRateRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;

/**
 * Prices a subscription period. Months are rounded up (minimum 1). The rate used is the active one for the
 * plan and vehicle type with the longest duration that the period reaches, so longer periods unlock their
 * discount tier.
 */
@Component
public class SubscriptionPricing {

    private final PlanRateRepository planRateRepository;

    public SubscriptionPricing(PlanRateRepository planRateRepository) {
        this.planRateRepository = planRateRepository;
    }

    public BigDecimal quote(Plan plan, VehicleType vehicleType, LocalDate from, LocalDate to) {
        if (to == null) {
            throw new IllegalArgumentException("endDate is required to price a subscription.");
        }
        int months = billedMonths(from, to);
        PlanRate rate = planRateRepository.findByPlanIdAndVehicleTypeAndActiveTrue(plan.getId(), vehicleType).stream()
                .filter(r -> r.getDurationMonths() <= months)
                .max(Comparator.comparing(PlanRate::getDurationMonths))
                .orElseThrow(() -> new IllegalStateException("No active rate for plan " + plan.getId()
                        + ", vehicle type " + vehicleType + " and " + months + " month(s)."));
        return rate.priceFor(months);
    }

    static int billedMonths(LocalDate from, LocalDate to) {
        long full = ChronoUnit.MONTHS.between(from, to);
        boolean partial = from.plusMonths(full).isBefore(to);
        return (int) Math.max(1, full + (partial ? 1 : 0));
    }
}
