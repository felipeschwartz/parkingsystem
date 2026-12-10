package com.github.felipeschwartz.parkingsystem.service;

import com.github.felipeschwartz.parkingsystem.mapper.CycleAvoidingMappingContext;
import com.github.felipeschwartz.parkingsystem.mapper.SubscriptionContractMapper;
import com.github.felipeschwartz.parkingsystem.model.dto.SubscriptionContractDTO;
import com.github.felipeschwartz.parkingsystem.model.entity.Payment;
import com.github.felipeschwartz.parkingsystem.model.entity.Plan;
import com.github.felipeschwartz.parkingsystem.model.entity.SubscriptionContract;
import com.github.felipeschwartz.parkingsystem.model.entity.User;
import com.github.felipeschwartz.parkingsystem.model.entity.Vehicle;
import com.github.felipeschwartz.parkingsystem.model.enums.PaymentStatus;
import com.github.felipeschwartz.parkingsystem.model.enums.SubscripionStatus;
import com.github.felipeschwartz.parkingsystem.repository.PaymentRepository;
import com.github.felipeschwartz.parkingsystem.repository.PlanRepository;
import com.github.felipeschwartz.parkingsystem.repository.SubscriptionContractRepository;
import com.github.felipeschwartz.parkingsystem.repository.UserRepository;
import com.github.felipeschwartz.parkingsystem.repository.VehicleRepository;
import com.github.felipeschwartz.parkingsystem.service.exceptions.ObjectNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Service
public class SubscriptionContractService {

    private Logger logger = LoggerFactory.getLogger(PaymentService.class.getName());
    private final SubscriptionContractRepository subscriptionContractRepository;
    private final SubscriptionContractMapper subscriptionContractMapper;
    private final CycleAvoidingMappingContext context;
    private final PlanRepository planRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final SubscriptionPricing pricing;

    public SubscriptionContractService(SubscriptionContractRepository subscriptionContractRepository, SubscriptionContractMapper subscriptionContractMapper, CycleAvoidingMappingContext context, PlanRepository planRepository, VehicleRepository vehicleRepository, UserRepository userRepository, PaymentRepository paymentRepository, SubscriptionPricing pricing) {
        this.subscriptionContractRepository = subscriptionContractRepository;
        this.subscriptionContractMapper = subscriptionContractMapper;
        this.context = context;
        this.planRepository = planRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.pricing = pricing;
    }

    @Transactional(readOnly = true)
    public Page<SubscriptionContractDTO> findAll(Integer page, Integer pageSize) {
        logger.info("Finding all Subscription contracts records");
        Page<SubscriptionContractDTO> contracts = subscriptionContractRepository.findAllWithUsers(PageRequests.of(page, pageSize))
                .map(entity -> subscriptionContractMapper.toDTO(entity, context));
        return contracts;
    }

    @Transactional(readOnly = true)
    public SubscriptionContractDTO findById(Long id) {
        logger.info("Finding Subscription contract record with id {}", id);
        SubscriptionContract subscriptionContract = subscriptionContractRepository.findById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Subscription contract with id " + id + " not found!"));
        SubscriptionContractDTO subscriptionContractDTO = subscriptionContractMapper.toDTO(subscriptionContract, context);
        return subscriptionContractDTO;
    }

    @Transactional
    public SubscriptionContractDTO create(SubscriptionContractDTO dto) {
        logger.info("Creating Subscription contract record {}", dto);
        validateDates(dto.startDate(), dto.endDate());
        Plan plan = planRepository.findById(dto.pId())
                .orElseThrow(() -> new ObjectNotFoundException("Plan with id " + dto.pId() + " not found!"));
        Vehicle vehicle = vehicleRepository.findById(dto.vehicle().id())
                .orElseThrow(() -> new ObjectNotFoundException("Vehicle with id " + dto.vehicle().id() + " not found!"));
        User user = userRepository.findById(dto.user().id())
                .orElseThrow(() -> new ObjectNotFoundException("User with id " + dto.user().id() + " not found!"));
        SubscriptionContract subscriptionToSave = subscriptionContractMapper.toEntity(dto);
        subscriptionToSave.setPlan(plan);
        subscriptionToSave.setVehicle(vehicle);
        subscriptionToSave.setUser(user);

        // The contract only becomes ACTIVE once its first payment is PAID (a zero amount is born PAID).
        BigDecimal amount = pricing.quote(plan, vehicle.getType(), dto.startDate(), dto.endDate());
        subscriptionToSave.setStatus(SubscripionStatus.PENDING_PAYMENT);

        SubscriptionContract savedSubscription =  subscriptionContractRepository.save(subscriptionToSave);
        Payment payment = Payment.forContract(savedSubscription, amount, null);
        paymentRepository.save(payment);
        if (payment.getPaymentStatus() == PaymentStatus.PAID) {
            savedSubscription.setStatus(SubscripionStatus.ACTIVE);
        }
        Set<SubscriptionContract> currentContracts = plan.getSubscriptionContracts();
        if (currentContracts == null) {
            currentContracts = new HashSet<>();
        }
        currentContracts.add(savedSubscription);
        plan.setSubscriptionContracts(currentContracts);
        planRepository.save(plan);
        SubscriptionContractDTO subscriptionContractDTO = subscriptionContractMapper.toDTO(savedSubscription, context);

        return subscriptionContractDTO;
    }

    @Transactional
    public SubscriptionContractDTO update(SubscriptionContractDTO dto) {
        logger.info("Updating Subscription contract with id {}", dto.id());
        SubscriptionContract existingSubscription = subscriptionContractRepository.findById(dto.id())
                .orElseThrow(() -> new ObjectNotFoundException("Subscription contract with id " + dto.id() + " not found!"));
        SubscripionStatus statusBefore = existingSubscription.getStatus();
        subscriptionContractMapper.updateSubscriptionContractFromDto(dto, existingSubscription);
        // PENDING_PAYMENT is only left by paying the contract's payment, never by a plain update
        // (the DTO defaults a missing status to ACTIVE, which would skip the payment).
        if (statusBefore == SubscripionStatus.PENDING_PAYMENT || existingSubscription.getStatus() == SubscripionStatus.PENDING_PAYMENT) {
            existingSubscription.setStatus(statusBefore);
        }
        existingSubscription.setUpdatedAt(LocalDateTime.now());
        SubscriptionContractDTO updatedSubscriptionDTO = subscriptionContractMapper.toDTO(existingSubscription, context);
        return updatedSubscriptionDTO;
    }

    @Transactional
    public void delete(Long id) {
        logger.info("Deleting Subscription contract record {}", id);
        if (!subscriptionContractRepository.existsById(id)) {
            throw new ObjectNotFoundException("Subscription contract with id " + id + " not found!");
        }
        subscriptionContractRepository.deleteById(id);
    }

    @Transactional
    public SubscriptionContractDTO renew(Long id, SubscriptionContractDTO dto) {
        logger.info("Renewing Subscription contract record {}", id);
        SubscriptionContract existingSubscription = subscriptionContractRepository.findById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Subscription contract with id " + id + " not found!"));
        if (dto.endDate() == null) {
            throw new IllegalArgumentException("New end date must be provided in the DTO for renewal.");
        }

        // The new end date only takes effect once the renewal payment is PAID (a zero amount is born PAID).
        existingSubscription.validateRenewal(dto.endDate());
        if (paymentRepository.existsBySubscriptionContractIdAndPaymentStatusAndRenewalEndDateIsNotNull(id, PaymentStatus.PENDING)) {
            throw new IllegalStateException("Subscription contract " + id + " already has a pending renewal payment.");
        }
        BigDecimal amount = pricing.quote(existingSubscription.getPlan(), existingSubscription.getVehicle().getType(),
                existingSubscription.getEndDate(), dto.endDate());
        Payment payment = Payment.forContract(existingSubscription, amount, dto.endDate());
        paymentRepository.save(payment);
        if (payment.getPaymentStatus() == PaymentStatus.PAID) {
            existingSubscription.renew(dto.endDate());
        }
        existingSubscription.setUpdatedAt(LocalDateTime.now());
        SubscriptionContractDTO updatedSubscriptionDTO = subscriptionContractMapper.toDTO(existingSubscription, context);
        return updatedSubscriptionDTO;
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("startDate cannot be null or before today.");
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate cannot be earlier than startDate.");
        }
    }

}
