package com.github.felipeschwartz.parkingsystem.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "plan_rate")
public class PlanRate implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = true)
    @JsonIgnore
    private Plan plan;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 20)
    private VehicleType vehicleType;

    @Column(name = "duration_months", length = 10, nullable = false)
    private Integer durationMonths;

    @Column(name = "monthly_price", length = 10, nullable = false)
    private BigDecimal monthlyPrice;

    @Column
    private BigDecimal discountPercent;

    @Column
    private Boolean active;

    @Column
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public PlanRate() {
    }

    public PlanRate(Long id, Plan plan,VehicleType vehicleType, Integer durationMonths, BigDecimal monthlyPrice, BigDecimal discountPercent, Boolean active) {
        this.id = id;
        this.plan = plan;
        this.vehicleType = vehicleType;
        this.durationMonths = durationMonths;
        this.monthlyPrice = monthlyPrice;
        this.discountPercent = discountPercent;
        this.active = active;
    }

    /** Total for {@code months} months at this rate: monthlyPrice x months, minus the discount percent. */
    public BigDecimal priceFor(int months) {
        if (monthlyPrice == null) {
            throw new IllegalStateException("monthlyPrice cannot be null");
        }
        if (months < 1) {
            throw new IllegalArgumentException("months must be at least 1");
        }
        BigDecimal discount = (discountPercent == null) ? BigDecimal.ZERO : discountPercent;
        BigDecimal factor = BigDecimal.ONE.subtract(discount.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        return monthlyPrice.multiply(BigDecimal.valueOf(months)).multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    public Integer getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(Integer durationMonths) {
        this.durationMonths = durationMonths;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public void setMonthlyPrice(BigDecimal monthlyPrice) {
        this.monthlyPrice = monthlyPrice;
    }

    public BigDecimal getDiscountPercent() {
        return discountPercent;
    }

    public void setDiscountPercent(BigDecimal disccount) {
        this.discountPercent = disccount;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    // A rate that has not been saved yet has no id, so it is only equal to itself. Comparing null ids made every
    // unsaved rate equal to every other one, and a Set<PlanRate> (Plan.rates) silently kept only the first.
    // The hash is constant so it does not change when the id is assigned on save.
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlanRate planRate)) return false;
        return getId() != null && Objects.equals(getId(), planRate.getId());
    }

    @Override
    public int hashCode() {
        return PlanRate.class.hashCode();
    }

    public BigDecimal calculatePrice() {
        if (monthlyPrice == null) {
            throw new IllegalStateException("monthlyPrice não pode ser nulo");
        }

        BigDecimal discountPercent = (this.discountPercent == null)
                ? BigDecimal.ZERO
                : this.discountPercent;

        BigDecimal discountFactor = discountPercent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);

        return monthlyPrice
                .subtract(monthlyPrice.multiply(discountFactor))
                .setScale(2, RoundingMode.HALF_UP);
    }

}
