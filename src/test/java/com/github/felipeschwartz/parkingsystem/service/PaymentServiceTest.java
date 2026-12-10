package com.github.felipeschwartz.parkingsystem.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
import com.github.felipeschwartz.parkingsystem.TestDtos;
import com.github.felipeschwartz.parkingsystem.mapper.PaymentMapper;
import com.github.felipeschwartz.parkingsystem.model.dto.PayRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PixChargeDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.RefundRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.ParkingSessionSummaryDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PaymentDTO;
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
import com.github.felipeschwartz.parkingsystem.service.gateway.ChargeStatus;
import com.github.felipeschwartz.parkingsystem.service.gateway.FakePaymentGateway;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final PaymentMapper mapper = mock(PaymentMapper.class);
    private final ParkingSessionRepository sessionRepository = mock(ParkingSessionRepository.class);
    private final FakePaymentGateway gateway = new FakePaymentGateway("secret");
    private final PaymentService service = new PaymentService(paymentRepository, mapper, sessionRepository, gateway, 30);

    private PaymentDTO dto(Long id) {
        return TestDtos.payment(id);
    }

    @Test
    void findAllShouldMapEveryPaymentAndAddLinks() {
        Payment payment = new Payment();
        when(paymentRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(payment)));
        when(mapper.toDTO(payment)).thenReturn(dto(1L));

        Page<PaymentDTO> result = service.findAll(0, 10);

        assertEquals(1, result.getContent().size());
    }

    @Test
    void findByIdShouldReturnDtoWithLinks() {
        Payment payment = new Payment();
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(mapper.toDTO(payment)).thenReturn(dto(1L));

        assertEquals(1L, service.findById(1L).id());
    }

    @Test
    void findByIdShouldFailWhenMissing() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.empty());

        ObjectNotFoundException e = assertThrows(ObjectNotFoundException.class, () -> service.findById(1L));

        assertEquals("Payment not found by ID: 1", e.getMessage());
    }

    private ParkingSession closedSession(String amount) {
        ParkingSession session = new ParkingSession();
        session.setStatus(SessionStatus.CLOSED);
        session.setAmountCharged(new BigDecimal(amount));
        return session;
    }

    private PaymentDTO createRequest(Long sessionId) {
        ParkingSessionSummaryDTO summary = new ParkingSessionSummaryDTO(
                sessionId, null, null, null, null, null, null, null, null, null, null, null);
        return new PaymentDTO(null, summary, null, null, new BigDecimal("999.00"), null, null, PaymentStatus.PAID,
                "REF-1", null, null, null, null);
    }

    private Payment pendingPayment() {
        Payment payment = new Payment();
        payment.setAmount(new BigDecimal("20.00"));
        payment.setPaymentStatus(PaymentStatus.PENDING);
        return payment;
    }

    private void stubFind(Payment payment) {
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(mapper.toDTO(payment)).thenReturn(dto(3L));
    }

    @Test
    void createShouldUseTheSessionAmountAndStartPending() {
        ParkingSession session = closedSession("20.00");
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDTO(any(Payment.class))).thenReturn(dto(2L));

        service.create(createRequest(10L));

        verify(paymentRepository).save(argThat(p ->
                p.getAmount().compareTo(new BigDecimal("20.00")) == 0
                        && p.getPaymentStatus() == PaymentStatus.PENDING
                        && p.getParkingSession() == session
                        && "REF-1".equals(p.getReference())));
    }

    @Test
    void createShouldBeBornPaidWhenSessionAmountIsZero() {
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(closedSession("0.00")));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(mapper.toDTO(any(Payment.class))).thenReturn(dto(2L));

        service.create(createRequest(10L));

        verify(paymentRepository).save(argThat(p ->
                p.getPaymentStatus() == PaymentStatus.PAID && p.getPaymentDate() != null));
    }

    @Test
    void createShouldRequireAParkingSession() {
        assertThrows(IllegalArgumentException.class, () -> service.create(dto(null)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createShouldFailWhenSessionIsMissing() {
        when(sessionRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.create(createRequest(10L)));
    }

    @Test
    void createShouldRejectASessionThatIsStillOpen() {
        ParkingSession session = closedSession("20.00");
        session.setStatus(SessionStatus.OPEN);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        assertThrows(IllegalStateException.class, () -> service.create(createRequest(10L)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createShouldRejectASessionThatAlreadyHasAPayment() {
        ParkingSession session = closedSession("20.00");
        session.setPayment(new Payment());
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        assertThrows(IllegalStateException.class, () -> service.create(createRequest(10L)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void payShouldMarkPendingPaymentAsPaid() {
        Payment payment = pendingPayment();
        stubFind(payment);

        service.pay(3L, new PayRequestDTO(PaymentMethod.PIX, "TX-9"));

        assertEquals(PaymentStatus.PAID, payment.getPaymentStatus());
        assertEquals(PaymentMethod.PIX, payment.getPaymentMethod());
        assertEquals("TX-9", payment.getReference());
        assertNotNull(payment.getPaymentDate());
    }

    @Test
    void payShouldNotPayTwice() {
        Payment payment = pendingPayment();
        payment.setPaymentStatus(PaymentStatus.PAID);
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class,
                () -> service.pay(3L, new PayRequestDTO(PaymentMethod.CASH, null)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void payShouldFailWhenMissing() {
        when(paymentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class,
                () -> service.pay(3L, new PayRequestDTO(PaymentMethod.CASH, null)));
    }

    @Test
    void updateShouldFailWhenMissing() {
        when(paymentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.update(dto(3L)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void updateShouldNeverChangeTheAmount() {
        Payment payment = pendingPayment();
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, new BigDecimal("1.00"), null, PaymentMethod.CASH,
                null, "NEW-REF", null, null, null, null);

        service.update(input);

        assertEquals(new BigDecimal("20.00"), payment.getAmount());
        assertEquals(PaymentMethod.CASH, payment.getPaymentMethod());
        assertEquals("NEW-REF", payment.getReference());
    }

    @Test
    void updateToPaidShouldRequireAPaymentMethod() {
        Payment payment = pendingPayment();
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(payment));
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.PAID, null, null, null, null, null);

        assertThrows(IllegalArgumentException.class, () -> service.update(input));
        assertEquals(PaymentStatus.PENDING, payment.getPaymentStatus());
    }

    @Test
    void updateShouldFollowTheStatusRules() {
        Payment payment = pendingPayment();
        payment.setPaymentStatus(PaymentStatus.CANCELLED);
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(payment));
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.PENDING, null, null, null, null, null);

        assertThrows(IllegalStateException.class, () -> service.update(input));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void updateShouldRefundAPaidPayment() {
        Payment payment = pendingPayment();
        payment.setPaymentStatus(PaymentStatus.PAID);
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.REFUNDED, null, null, null, null, null);

        service.update(input);

        assertEquals(PaymentStatus.REFUNDED, payment.getPaymentStatus());
    }

    @Test
    void updateShouldNotTouchTheSession() {
        ParkingSession session = closedSession("20.00");
        Payment payment = pendingPayment();
        payment.setParkingSession(session);
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, PaymentMethod.CASH, PaymentStatus.PAID,
                null, null, null, null, null);

        service.update(input);

        verify(sessionRepository, never()).save(any());
        assertNull(session.getExitTime());
    }

    private SubscriptionContract contract(SubscripionStatus status, LocalDate endDate) {
        SubscriptionContract contract = new SubscriptionContract();
        contract.setId(7L);
        contract.setStatus(status);
        contract.setEndDate(endDate);
        return contract;
    }

    private Payment contractPayment(SubscriptionContract contract, LocalDate renewalEndDate) {
        Payment payment = pendingPayment();
        payment.setSubscriptionContract(contract);
        payment.setRenewalEndDate(renewalEndDate);
        return payment;
    }

    @Test
    void payingTheInitialChargeShouldActivateThePendingContract() {
        SubscriptionContract contract = contract(SubscripionStatus.PENDING_PAYMENT, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, null);
        stubFind(payment);

        service.pay(3L, new PayRequestDTO(PaymentMethod.PIX, null));

        assertEquals(SubscripionStatus.ACTIVE, contract.getStatus());
        assertEquals(LocalDate.of(2027, 1, 31), contract.getEndDate());
    }

    @Test
    void payingARenewalShouldApplyTheNewEndDate() {
        SubscriptionContract contract = contract(SubscripionStatus.ACTIVE, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, LocalDate.of(2027, 4, 30));
        stubFind(payment);

        service.pay(3L, new PayRequestDTO(PaymentMethod.CASH, null));

        assertEquals(SubscripionStatus.ACTIVE, contract.getStatus());
        assertEquals(LocalDate.of(2027, 4, 30), contract.getEndDate());
    }

    @Test
    void payingShouldFailWhenTheContractWasCancelled() {
        SubscriptionContract contract = contract(SubscripionStatus.CANCELLED, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, null);
        when(paymentRepository.findById(3L)).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class, () -> service.pay(3L, new PayRequestDTO(PaymentMethod.PIX, null)));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void cancellingTheInitialChargeShouldCancelThePendingContract() {
        SubscriptionContract contract = contract(SubscripionStatus.PENDING_PAYMENT, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, null);
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.CANCELLED, null, null, null, null, null);

        service.update(input);

        assertEquals(SubscripionStatus.CANCELLED, contract.getStatus());
    }

    @Test
    void refundingTheInitialChargeShouldCancelTheContract() {
        SubscriptionContract contract = contract(SubscripionStatus.ACTIVE, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, null);
        payment.setPaymentStatus(PaymentStatus.PAID);
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.REFUNDED, null, null, null, null, null);

        service.update(input);

        assertEquals(SubscripionStatus.CANCELLED, contract.getStatus());
    }

    @Test
    void cancellingARenewalShouldLeaveTheContractAlone() {
        SubscriptionContract contract = contract(SubscripionStatus.ACTIVE, LocalDate.of(2027, 1, 31));
        Payment payment = contractPayment(contract, LocalDate.of(2027, 4, 30));
        stubFind(payment);
        PaymentDTO input = new PaymentDTO(3L, null, null, null, null, null, null, PaymentStatus.CANCELLED, null, null, null, null, null);

        service.update(input);

        assertEquals(SubscripionStatus.ACTIVE, contract.getStatus());
        assertEquals(LocalDate.of(2027, 1, 31), contract.getEndDate());
    }

    @Test
    void findByContractShouldMapThePaymentsOfTheContract() {
        Payment payment = new Payment();
        when(paymentRepository.findBySubscriptionContractIdOrderByIdDesc(7L)).thenReturn(List.of(payment));
        when(mapper.toDTO(payment)).thenReturn(dto(1L));

        assertEquals(1, service.findByContract(7L).size());
    }

    @Test
    void refundShouldMarkAPaidPaymentAsRefundedWithDateAndReason() {
        Payment payment = pendingPayment();
        payment.setPaymentStatus(PaymentStatus.PAID);
        stubFind(payment);

        service.refund(3L, new RefundRequestDTO("  charged twice  "));

        assertEquals(PaymentStatus.REFUNDED, payment.getPaymentStatus());
        assertEquals("charged twice", payment.getRefundReason());
        assertNotNull(payment.getRefundDate());
    }

    @Test
    void refundShouldRejectAPaymentThatIsNotPaid() {
        Payment payment = pendingPayment();
        stubFind(payment);

        assertThrows(IllegalStateException.class, () -> service.refund(3L, new RefundRequestDTO("x")));

        assertEquals(PaymentStatus.PENDING, payment.getPaymentStatus());
        assertNull(payment.getRefundDate());
        assertNull(payment.getRefundReason());
    }

    @Test
    void refundShouldRejectARefundedPayment() {
        Payment payment = pendingPayment();
        payment.setPaymentStatus(PaymentStatus.REFUNDED);
        stubFind(payment);

        assertThrows(IllegalStateException.class, () -> service.refund(3L, new RefundRequestDTO("again")));
    }

    @Test
    void refundShouldFailWhenThePaymentIsMissing() {
        when(paymentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.refund(3L, new RefundRequestDTO("x")));
    }

    @Test
    void refundingTheInitialPaymentShouldCancelTheContract() {
        SubscriptionContract contract = contract(SubscripionStatus.ACTIVE, LocalDate.now().plusMonths(3));
        Payment payment = contractPayment(contract, null);
        payment.setPaymentStatus(PaymentStatus.PAID);
        stubFind(payment);

        service.refund(3L, new RefundRequestDTO("customer gave up"));

        assertEquals(SubscripionStatus.CANCELLED, contract.getStatus());
    }

    @Test
    void createPixChargeShouldStoreTheExternalIdAndKeepThePaymentPending() {
        Payment payment = pendingPayment();
        stubFind(payment);

        PixChargeDTO charge = service.createPixCharge(3L);

        assertEquals(3L, charge.paymentId());
        assertEquals(ChargeStatus.PENDING, charge.status());
        assertNotNull(charge.pixCopyPaste());
        assertNotNull(charge.pixQrCodeBase64());
        assertEquals(charge.externalId(), payment.getReference());
        assertEquals(PaymentStatus.PENDING, payment.getPaymentStatus());
        verify(paymentRepository).save(payment);
    }

    @Test
    void createPixChargeShouldReturnTheSameChargeWhenCalledAgain() {
        stubFind(pendingPayment());

        PixChargeDTO first = service.createPixCharge(3L);
        PixChargeDTO again = service.createPixCharge(3L);

        assertEquals(first.externalId(), again.externalId());
        assertEquals(first.pixCopyPaste(), again.pixCopyPaste());
    }

    @Test
    void createPixChargeShouldRejectAPaymentThatIsNotPending() {
        for (PaymentStatus status : new PaymentStatus[]{PaymentStatus.PAID, PaymentStatus.FAILED,
                PaymentStatus.CANCELLED, PaymentStatus.REFUNDED}) {
            Payment payment = pendingPayment();
            payment.setPaymentStatus(status);
            stubFind(payment);

            assertThrows(IllegalStateException.class, () -> service.createPixCharge(3L), status.name());
            assertNull(payment.getReference());
        }
    }

    @Test
    void createPixChargeShouldFailWhenThePaymentIsMissing() {
        when(paymentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.createPixCharge(3L));
    }

    @Test
    void createPixChargeShouldWorkForAContractPayment() {
        SubscriptionContract contract = contract(SubscripionStatus.PENDING_PAYMENT, LocalDate.now().plusMonths(3));
        Payment payment = contractPayment(contract, null);
        stubFind(payment);

        PixChargeDTO charge = service.createPixCharge(3L);

        assertEquals(charge.externalId(), payment.getReference());
    }
}
