package com.github.felipeschwartz.parkingsystem.service;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
import com.github.felipeschwartz.parkingsystem.TestDtos;
import com.github.felipeschwartz.parkingsystem.mapper.CycleAvoidingMappingContext;
import com.github.felipeschwartz.parkingsystem.mapper.SubscriptionContractMapper;
import com.github.felipeschwartz.parkingsystem.model.dto.SubscriptionContractDTO;
import com.github.felipeschwartz.parkingsystem.model.entity.*;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus;
import com.github.felipeschwartz.parkingsystem.model.enums.SubscripionStatus;
import com.github.felipeschwartz.parkingsystem.repository.*;
import com.github.felipeschwartz.parkingsystem.service.exceptions.ObjectNotFoundException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SubscriptionContractServiceTest {

    private final SubscriptionContractRepository repository = mock(SubscriptionContractRepository.class);
    private final SubscriptionContractMapper mapper = mock(SubscriptionContractMapper.class);
    private final PlanRepository planRepository = mock(PlanRepository.class);
    private final VehicleRepository vehicleRepository = mock(VehicleRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final SubscriptionPricing pricing = mock(SubscriptionPricing.class);
    private final SubscriptionContractService service = new SubscriptionContractService(repository, mapper,
            mock(CycleAvoidingMappingContext.class), planRepository, vehicleRepository, userRepository,
            paymentRepository, pricing);

    private SubscriptionContractDTO dto(Long id) {
        return TestDtos.subscriptionContract(id);
    }

    private SubscriptionContractDTO createRequest(LocalDate start, LocalDate end) {
        return TestDtos.subscriptionContract(1L, 2L, 3L, start, end);
    }

    private SubscriptionContract activeContract(LocalDate end) {
        SubscriptionContract contract = new SubscriptionContract();
        contract.setStatus(SubscripionStatus.ACTIVE);
        contract.setStartDate(LocalDate.now().minusDays(5));
        contract.setEndDate(end);
        return contract;
    }

    @Test
    void findAllShouldMapEveryContractAndAddLinks() {
        SubscriptionContract contract = new SubscriptionContract();
        when(repository.findAllWithUsers(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(contract)));
        when(mapper.toDTO(eq(contract), any(CycleAvoidingMappingContext.class))).thenReturn(dto(1L));

        Page<SubscriptionContractDTO> result = service.findAll(0, 10);

        assertEquals(1, result.getContent().size());
    }

    @Test
    void findByIdShouldReturnDtoWithLinks() {
        SubscriptionContract contract = new SubscriptionContract();
        when(repository.findById(1L)).thenReturn(Optional.of(contract));
        when(mapper.toDTO(eq(contract), any(CycleAvoidingMappingContext.class))).thenReturn(dto(1L));

        assertEquals(1L, service.findById(1L).id());
    }

    @Test
    void findByIdShouldFailWhenMissing() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        ObjectNotFoundException e = assertThrows(ObjectNotFoundException.class, () -> service.findById(1L));

        assertEquals("Subscription contract with id 1 not found!", e.getMessage());
    }

    @Test
    void createShouldWireRelationsAndRegisterContractOnThePlan() {
        Plan plan = new Plan(1L, "Gold");
        Vehicle vehicle = new Vehicle();
        User user = new UserIndividual();
        SubscriptionContract entity = new SubscriptionContract();
        SubscriptionContractDTO request = createRequest(LocalDate.now(), LocalDate.now().plusMonths(1));
        when(planRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle));
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(pricing.quote(any(), any(), any(), any())).thenReturn(new BigDecimal("100.00"));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(9L));

        SubscriptionContractDTO result = service.create(request);

        assertSame(plan, entity.getPlan());
        assertSame(vehicle, entity.getVehicle());
        assertSame(user, entity.getUser());
        assertTrue(plan.getSubscriptionContracts().contains(entity));
        verify(planRepository).save(plan);
    }

    @Test
    void createShouldCreateTheContractSetWhenPlanHasNone() {
        Plan plan = new Plan(1L, "Gold");
        plan.setSubscriptionContracts(null);
        SubscriptionContract entity = new SubscriptionContract();
        SubscriptionContractDTO request = createRequest(LocalDate.now(), null);
        when(planRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(new Vehicle()));
        when(userRepository.findById(3L)).thenReturn(Optional.of(new UserIndividual()));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(pricing.quote(any(), any(), any(), any())).thenReturn(new BigDecimal("100.00"));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(9L));

        service.create(request);

        assertEquals(1, plan.getSubscriptionContracts().size());
    }

    @Test
    void createShouldRejectStartDateInThePast() {
        SubscriptionContractDTO request = createRequest(LocalDate.now().minusDays(1), null);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.create(request));

        assertEquals("startDate cannot be null or before today.", e.getMessage());
    }

    @Test
    void createShouldRejectMissingStartDate() {
        assertThrows(IllegalArgumentException.class, () -> service.create(createRequest(null, null)));
    }

    @Test
    void createShouldRejectEndDateBeforeStartDate() {
        SubscriptionContractDTO request = createRequest(LocalDate.now().plusDays(5), LocalDate.now().plusDays(1));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.create(request));

        assertEquals("endDate cannot be earlier than startDate.", e.getMessage());
    }

    @Test
    void createShouldFailWhenPlanIsMissing() {
        when(planRepository.findById(1L)).thenReturn(Optional.empty());

        ObjectNotFoundException e = assertThrows(ObjectNotFoundException.class,
                () -> service.create(createRequest(LocalDate.now(), null)));

        assertEquals("Plan with id 1 not found!", e.getMessage());
    }

    @Test
    void createShouldFailWhenVehicleIsMissing() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(new Plan(1L, "Gold")));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.empty());

        ObjectNotFoundException e = assertThrows(ObjectNotFoundException.class,
                () -> service.create(createRequest(LocalDate.now(), null)));

        assertEquals("Vehicle with id 2 not found!", e.getMessage());
    }

    @Test
    void createShouldFailWhenUserIsMissing() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(new Plan(1L, "Gold")));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(new Vehicle()));
        when(userRepository.findById(3L)).thenReturn(Optional.empty());

        ObjectNotFoundException e = assertThrows(ObjectNotFoundException.class,
                () -> service.create(createRequest(LocalDate.now(), null)));

        assertEquals("User with id 3 not found!", e.getMessage());
    }

    @Test
    void updateShouldApplyDtoOnExistingContract() {
        SubscriptionContract entity = new SubscriptionContract();
        SubscriptionContractDTO input = dto(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(4L));

        SubscriptionContractDTO result = service.update(input);

        verify(mapper).updateSubscriptionContractFromDto(input, entity);
        assertNotNull(entity.getUpdatedAt());
    }

    @Test
    void updateShouldFailWhenMissing() {
        when(repository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.update(dto(4L)));
    }

    @Test
    void deleteShouldRemoveExistingContract() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteShouldFailWhenMissing() {
        when(repository.existsById(1L)).thenReturn(false);

        assertThrows(ObjectNotFoundException.class, () -> service.delete(1L));
        verify(repository, never()).deleteById(any());
    }

    @Test
    void createShouldLeaveTheContractPendingPaymentAndChargeThePlanPrice() {
        SubscriptionContract entity = new SubscriptionContract();
        SubscriptionContractDTO request = createRequest(LocalDate.now(), LocalDate.now().plusMonths(1));
        when(planRepository.findById(1L)).thenReturn(Optional.of(new Plan(1L, "Gold")));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(new Vehicle()));
        when(userRepository.findById(3L)).thenReturn(Optional.of(new UserIndividual()));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(pricing.quote(any(), any(), any(), any())).thenReturn(new BigDecimal("100.00"));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(9L));

        service.create(request);

        assertEquals(SubscripionStatus.PENDING_PAYMENT, entity.getStatus());
        verify(paymentRepository).save(argThat(p -> p.getSubscriptionContract() == entity
                && p.getRenewalEndDate() == null
                && p.getPaymentStatus() == PaymentStatus.PENDING
                && p.getAmount().compareTo(new BigDecimal("100.00")) == 0));
    }

    @Test
    void createShouldActivateTheContractRightAwayWhenThePlanIsFree() {
        SubscriptionContract entity = new SubscriptionContract();
        SubscriptionContractDTO request = createRequest(LocalDate.now(), LocalDate.now().plusMonths(1));
        when(planRepository.findById(1L)).thenReturn(Optional.of(new Plan(1L, "Free")));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(new Vehicle()));
        when(userRepository.findById(3L)).thenReturn(Optional.of(new UserIndividual()));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(pricing.quote(any(), any(), any(), any())).thenReturn(new BigDecimal("0.00"));
        when(repository.save(entity)).thenReturn(entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(9L));

        service.create(request);

        assertEquals(SubscripionStatus.ACTIVE, entity.getStatus());
        verify(paymentRepository).save(argThat(p -> p.getPaymentStatus() == PaymentStatus.PAID));
    }

    @Test
    void createShouldNotSaveAnythingWhenThereIsNoRateToPriceIt() {
        SubscriptionContractDTO request = createRequest(LocalDate.now(), LocalDate.now().plusMonths(1));
        when(planRepository.findById(1L)).thenReturn(Optional.of(new Plan(1L, "Gold")));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(new Vehicle()));
        when(userRepository.findById(3L)).thenReturn(Optional.of(new UserIndividual()));
        when(mapper.toEntity(request)).thenReturn(new SubscriptionContract());
        when(pricing.quote(any(), any(), any(), any())).thenThrow(new IllegalStateException("No active rate"));

        assertThrows(IllegalStateException.class, () -> service.create(request));
        verify(repository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void updateShouldNotActivateAContractThatIsStillPendingPayment() {
        SubscriptionContract entity = activeContract(LocalDate.now().plusMonths(1));
        entity.setStatus(SubscripionStatus.PENDING_PAYMENT);
        SubscriptionContractDTO input = dto(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        doAnswer(inv -> {
            entity.setStatus(SubscripionStatus.ACTIVE);
            return null;
        }).when(mapper).updateSubscriptionContractFromDto(input, entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(4L));

        service.update(input);

        assertEquals(SubscripionStatus.PENDING_PAYMENT, entity.getStatus());
    }

    @Test
    void updateShouldNotMoveAnActiveContractBackToPendingPayment() {
        SubscriptionContract entity = activeContract(LocalDate.now().plusMonths(1));
        SubscriptionContractDTO input = dto(4L);
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        doAnswer(inv -> {
            entity.setStatus(SubscripionStatus.PENDING_PAYMENT);
            return null;
        }).when(mapper).updateSubscriptionContractFromDto(input, entity);
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(4L));

        service.update(input);

        assertEquals(SubscripionStatus.ACTIVE, entity.getStatus());
    }

    @Test
    void renewShouldChargeTheExtraPeriodAndKeepTheEndDateUntilPaid() {
        LocalDate oldEnd = LocalDate.now().plusMonths(1);
        LocalDate newEnd = LocalDate.now().plusMonths(3);
        SubscriptionContract entity = activeContract(oldEnd);
        entity.setPlan(new Plan(1L, "Gold"));
        entity.setVehicle(new Vehicle());
        SubscriptionContractDTO input = TestDtos.subscriptionContract(null, null, null, null, newEnd);
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        when(pricing.quote(any(), any(), eq(oldEnd), eq(newEnd))).thenReturn(new BigDecimal("50.00"));
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(4L));

        service.renew(4L, input);

        assertEquals(oldEnd, entity.getEndDate());
        verify(paymentRepository).save(argThat(p -> p.getSubscriptionContract() == entity
                && newEnd.equals(p.getRenewalEndDate())
                && p.getPaymentStatus() == PaymentStatus.PENDING));
    }

    @Test
    void renewShouldExtendRightAwayWhenTheExtraPeriodIsFree() {
        LocalDate newEnd = LocalDate.now().plusMonths(3);
        SubscriptionContract entity = activeContract(LocalDate.now().plusMonths(1));
        entity.setPlan(new Plan(1L, "Gold"));
        entity.setVehicle(new Vehicle());
        SubscriptionContractDTO input = TestDtos.subscriptionContract(null, null, null, null, newEnd);
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        when(pricing.quote(any(), any(), any(), any())).thenReturn(new BigDecimal("0.00"));
        when(mapper.toDTO(eq(entity), any(CycleAvoidingMappingContext.class))).thenReturn(dto(4L));

        service.renew(4L, input);

        assertEquals(newEnd, entity.getEndDate());
    }

    @Test
    void renewShouldRejectASecondPendingRenewal() {
        SubscriptionContract entity = activeContract(LocalDate.now().plusMonths(1));
        SubscriptionContractDTO input = TestDtos.subscriptionContract(null, null, null, null, LocalDate.now().plusMonths(3));
        when(repository.findById(4L)).thenReturn(Optional.of(entity));
        when(paymentRepository.existsBySubscriptionContractIdAndPaymentStatusAndRenewalEndDateIsNotNull(any(), eq(PaymentStatus.PENDING)))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.renew(4L, input));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void renewShouldRejectAContractThatIsNotActive() {
        SubscriptionContract entity = activeContract(LocalDate.now().plusMonths(1));
        entity.setStatus(SubscripionStatus.PENDING_PAYMENT);
        SubscriptionContractDTO input = TestDtos.subscriptionContract(null, null, null, null, LocalDate.now().plusMonths(3));
        when(repository.findById(4L)).thenReturn(Optional.of(entity));

        assertThrows(IllegalStateException.class, () -> service.renew(4L, input));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void renewShouldRequireANewEndDate() {
        when(repository.findById(4L)).thenReturn(Optional.of(activeContract(LocalDate.now().plusDays(1))));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.renew(4L, dto(4L)));

        assertEquals("New end date must be provided in the DTO for renewal.", e.getMessage());
    }

    @Test
    void renewShouldFailWhenContractIsMissing() {
        when(repository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(ObjectNotFoundException.class, () -> service.renew(4L, dto(4L)));
    }
}
