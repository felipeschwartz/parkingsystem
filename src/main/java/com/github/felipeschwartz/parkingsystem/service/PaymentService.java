package com.github.felipeschwartz.parkingsystem.service;

import com.github.felipeschwartz.parkingsystem.mapper.PaymentMapper;
import com.github.felipeschwartz.parkingsystem.model.dto.PayRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PaymentDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PixChargeDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.RefundRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.entity.ParkingSession;
import com.github.felipeschwartz.parkingsystem.model.entity.Payment;
import com.github.felipeschwartz.parkingsystem.model.entity.SubscriptionContract;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentMethod;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus;
import com.github.felipeschwartz.parkingsystem.model.enums.SessionStatus;
import com.github.felipeschwartz.parkingsystem.model.enums.SubscripionStatus;
import com.github.felipeschwartz.parkingsystem.repository.ParkingSessionRepository;
import com.github.felipeschwartz.parkingsystem.repository.PaymentRepository;
import com.github.felipeschwartz.parkingsystem.service.exceptions.ObjectNotFoundException;
import com.github.felipeschwartz.parkingsystem.service.gateway.GatewayCharge;
import com.github.felipeschwartz.parkingsystem.service.gateway.PaymentGateway;
import com.github.felipeschwartz.parkingsystem.service.gateway.PixChargeRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus.PAID;

@Service
public class PaymentService {
    private Logger logger = LoggerFactory.getLogger(PaymentService.class.getName());

    private final PaymentRepository paymentRepository;
    private final PaymentMapper mapper;
    private final ParkingSessionRepository parkingSessionRepository;
    private final PaymentGateway paymentGateway;
    private final Duration pixTtl;

    public PaymentService(PaymentRepository paymentRepository, PaymentMapper mapper,
                          ParkingSessionRepository parkingSessionRepository, PaymentGateway paymentGateway,
                          @Value("${payment.pix.ttl-minutes:30}") long pixTtlMinutes) {
        this.paymentRepository = paymentRepository;
        this.mapper = mapper;
        this.parkingSessionRepository = parkingSessionRepository;
        this.paymentGateway = paymentGateway;
        this.pixTtl = Duration.ofMinutes(pixTtlMinutes);
    }

    @Transactional(readOnly = true)
    public Page<PaymentDTO> findAll(Integer page, Integer pageSize) {
        logger.info("Finding all Payments!");
        Page<PaymentDTO> paymentDTOS = paymentRepository.findAll(PageRequests.of(page, pageSize))
                .map(mapper::toDTO);
        return paymentDTOS;
    }

    @Transactional(readOnly = true)
    public PaymentDTO findById(Long id) {
        logger.info("Finding Parking Lot!");
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Payment", id));
        PaymentDTO paymentDTO = mapper.toDTO(payment);
        return paymentDTO;
    }

    @Transactional(readOnly = true)
    public List<PaymentDTO> findByContract(Long contractId) {
        logger.info("Finding Payments of Subscription contract {}", contractId);
        return paymentRepository.findBySubscriptionContractIdOrderByIdDesc(contractId).stream()
                .map(mapper::toDTO)
                .toList();
    }

    @Transactional
    public PaymentDTO create(PaymentDTO paymentDTO) {
        logger.info("Creating Payment!");
        if (paymentDTO.parkingSession() == null || paymentDTO.parkingSession().id() == null) {
            throw new IllegalArgumentException("parkingSession.id is required to create a payment.");
        }
        Long sessionId = paymentDTO.parkingSession().id();
        ParkingSession session = parkingSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ObjectNotFoundException("ParkingSession", sessionId));
        if (session.getStatus() != SessionStatus.CLOSED) {
            throw new IllegalStateException("Payments can only be created for CLOSED sessions.");
        }
        if (session.getPayment() != null) {
            throw new IllegalStateException("ParkingSession " + sessionId + " already has a payment.");
        }
        if (session.getAmountCharged() == null) {
            throw new IllegalStateException("ParkingSession " + sessionId + " has no amount charged.");
        }

        // The amount always comes from the session; whatever the client sent is ignored.
        Payment payment = Payment.forSession(session, session.getAmountCharged());
        payment.setReference(paymentDTO.reference());
        return mapper.toDTO(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentDTO pay(Long id, PayRequestDTO request) {
        logger.info("Paying Payment with id: {}", id);
        Payment payment = findEntity(id);
        markPaid(payment, request.paymentMethod());
        if (request.reference() != null) {
            payment.setReference(request.reference());
        }
        return mapper.toDTO(paymentRepository.save(payment));
    }

    /**
     * Creates (or returns, when it already exists) the Pix charge of a PENDING payment and stores the provider's id
     * in {@code reference}. The payment stays PENDING until the provider confirms it.
     */
    @Transactional
    public PixChargeDTO createPixCharge(Long id) {
        logger.info("Creating Pix charge for Payment with id: {}", id);
        Payment payment = findEntity(id);
        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException("Only PENDING payments can be charged; payment " + id + " is "
                    + payment.getPaymentStatus() + ".");
        }
        GatewayCharge charge = paymentGateway.createPixCharge(new PixChargeRequest(
                "payment-" + id,
                String.valueOf(id),
                payment.getAmount(),
                describe(payment),
                payerEmail(payment),
                pixTtl));
        payment.setReference(charge.externalId());
        paymentRepository.save(payment);
        return new PixChargeDTO(id, charge.externalId(), charge.status(), charge.pixCopyPaste(),
                charge.pixQrCodeBase64(), charge.expiresAt());
    }

    private String describe(Payment payment) {
        if (payment.getSubscriptionContract() != null) {
            return "Parking subscription " + payment.getSubscriptionContract().getId();
        }
        return "Parking session " + (payment.getParkingSession() != null ? payment.getParkingSession().getId() : "");
    }

    private String payerEmail(Payment payment) {
        if (payment.getSubscriptionContract() != null && payment.getSubscriptionContract().getUser() != null) {
            return payment.getSubscriptionContract().getUser().getEmail();
        }
        ParkingSession session = payment.getParkingSession();
        if (session != null && session.getVehicle() != null && session.getVehicle().getUser() != null) {
            return session.getVehicle().getUser().getEmail();
        }
        return null;
    }

    @Transactional
    public PaymentDTO refund(Long id, RefundRequestDTO request) {
        logger.info("Refunding Payment with id: {}", id);
        Payment payment = findEntity(id);
        transition(payment, PaymentStatus.REFUNDED);
        payment.setRefundReason(request.reason().trim());
        return mapper.toDTO(paymentRepository.save(payment));
    }

    @Transactional
    public PaymentDTO update(PaymentDTO updated) {
        logger.info("Updating Payment with id: {}", updated.id());
        Payment entity = findEntity(updated.id());

        // Amount and parking session are not editable: they are fixed when the session is closed.
        PaymentStatus requested = updated.paymentStatus();
        if (requested != null && requested != entity.getPaymentStatus()) {
            if (requested == PAID) {
                markPaid(entity, updated.paymentMethod() != null ? updated.paymentMethod() : entity.getPaymentMethod());
            } else {
                transition(entity, requested);
            }
        } else if (updated.paymentMethod() != null) {
            entity.setPaymentMethod(updated.paymentMethod());
        }
        if (updated.reference() != null) {
            entity.setReference(updated.reference());
        }
        entity.setUpdatedAt(LocalDateTime.now());
        return mapper.toDTO(paymentRepository.save(entity));
    }

    private Payment findEntity(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Payment", id));
    }

    private void markPaid(Payment payment, PaymentMethod method) {
        if (method == null) {
            throw new IllegalArgumentException("paymentMethod is required to mark a payment as PAID.");
        }
        transition(payment, PAID);
        payment.setPaymentMethod(method);
        payment.setPaymentDate(LocalDateTime.now());
    }

    private void transition(Payment payment, PaymentStatus next) {
        PaymentStatus current = payment.getPaymentStatus();
        if (current == null || !current.canTransitionTo(next)) {
            throw new IllegalStateException("Cannot change payment status from " + current + " to " + next + ".");
        }
        payment.setPaymentStatus(next);
        if (next == PaymentStatus.REFUNDED) {
            payment.setRefundDate(LocalDateTime.now());
        }
        syncContract(payment, next);
    }

    /**
     * Keeps the subscription contract in step with its payment: PAID activates a new contract (or applies the
     * renewal end date); cancelling or refunding the initial payment cancels the contract.
     */
    private void syncContract(Payment payment, PaymentStatus next) {
        SubscriptionContract contract = payment.getSubscriptionContract();
        if (contract == null) {
            return;
        }
        boolean initialCharge = payment.getRenewalEndDate() == null;
        if (next == PAID) {
            if (contract.getStatus() == SubscripionStatus.PENDING_PAYMENT) {
                contract.setStatus(SubscripionStatus.ACTIVE);
            } else if (contract.getStatus() != SubscripionStatus.ACTIVE) {
                throw new IllegalStateException("Subscription contract " + contract.getId() + " is "
                        + contract.getStatus() + "; its payment cannot be settled.");
            }
            if (!initialCharge && (contract.getEndDate() == null || payment.getRenewalEndDate().isAfter(contract.getEndDate()))) {
                contract.setEndDate(payment.getRenewalEndDate());
            }
            contract.setUpdatedAt(LocalDateTime.now());
        } else if (initialCharge && (next == PaymentStatus.CANCELLED || next == PaymentStatus.REFUNDED)
                && (contract.getStatus() == SubscripionStatus.PENDING_PAYMENT || contract.getStatus() == SubscripionStatus.ACTIVE)) {
            contract.setStatus(SubscripionStatus.CANCELLED);
            contract.setUpdatedAt(LocalDateTime.now());
        }
    }

}
