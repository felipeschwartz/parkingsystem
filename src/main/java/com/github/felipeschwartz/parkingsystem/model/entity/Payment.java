package com.github.felipeschwartz.parkingsystem.model.entity;

import com.github.felipeschwartz.parkingsystem.model.enums.PaymentMethod;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "parking_session_id")
    private ParkingSession parkingSession;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_contract_id")
    private SubscriptionContract subscriptionContract;

    @Column(name = "renewal_end_date")
    private LocalDate renewalEndDate;

    @Column
    private BigDecimal amount;

    @Column(name = "payment_date")
    private LocalDateTime paymentDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status")
    private PaymentStatus paymentStatus;

    @Column
    private String reference;

    @Column(name = "refund_date")
    private LocalDateTime refundDate;

    @Column(name = "refund_reason", length = 255)
    private String refundReason;

    @Column(name = "created_date")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_date")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public Payment() {
    }

    public Payment(Long id, ParkingSession parkingSession, BigDecimal amount, LocalDateTime paymentDate, PaymentMethod paymentMethod, PaymentStatus paymentStatus, String reference, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.parkingSession = parkingSession;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.reference = reference;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /**
     * Builds the payment owed for a closed session. A zero amount (e.g. subscribers) needs no
     * money to change hands, so it is born PAID; anything else starts PENDING.
     */
    public static Payment forSession(ParkingSession session, BigDecimal amount) {
        Payment payment = new Payment();
        payment.setParkingSession(session);
        payment.applyInitialStatus(amount);
        return payment;
    }

    /**
     * Builds the payment owed for a subscription contract. renewalEndDate is null for the initial charge and the
     * new end date for a renewal. Zero amounts are born PAID, as in {@link #forSession}.
     */
    public static Payment forContract(SubscriptionContract contract, BigDecimal amount, LocalDate renewalEndDate) {
        Payment payment = new Payment();
        payment.setSubscriptionContract(contract);
        payment.setRenewalEndDate(renewalEndDate);
        payment.applyInitialStatus(amount);
        return payment;
    }

    private void applyInitialStatus(BigDecimal amount) {
        this.amount = amount;
        if (amount.signum() == 0) {
            this.paymentStatus = PaymentStatus.PAID;
            this.paymentDate = LocalDateTime.now();
        } else {
            this.paymentStatus = PaymentStatus.PENDING;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ParkingSession getParkingSession() {
        return parkingSession;
    }

    public void setParkingSession(ParkingSession parkingSession) {
        this.parkingSession = parkingSession;
    }

    public SubscriptionContract getSubscriptionContract() {
        return subscriptionContract;
    }

    public void setSubscriptionContract(SubscriptionContract subscriptionContract) {
        this.subscriptionContract = subscriptionContract;
    }

    public LocalDate getRenewalEndDate() {
        return renewalEndDate;
    }

    public void setRenewalEndDate(LocalDate renewalEndDate) {
        this.renewalEndDate = renewalEndDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public LocalDateTime getRefundDate() {
        return refundDate;
    }

    public void setRefundDate(LocalDateTime refundDate) {
        this.refundDate = refundDate;
    }

    public String getRefundReason() {
        return refundReason;
    }

    public void setRefundReason(String refundReason) {
        this.refundReason = refundReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdDate) {
        this.createdAt = createdDate;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedDate) {
        this.updatedAt = updatedDate;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Payment payment = (Payment) o;
        return Objects.equals(getId(), payment.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getId());
    }
}
