package com.github.felipeschwartz.parkingsystem.repository;

import com.github.felipeschwartz.parkingsystem.model.entity.Payment;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findBySubscriptionContractIdOrderByIdDesc(Long subscriptionContractId);

    boolean existsBySubscriptionContractIdAndPaymentStatusAndRenewalEndDateIsNotNull(Long subscriptionContractId, PaymentStatus paymentStatus);
}
