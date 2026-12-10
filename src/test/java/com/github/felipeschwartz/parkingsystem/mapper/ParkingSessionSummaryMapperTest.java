package com.github.felipeschwartz.parkingsystem.mapper;

import com.github.felipeschwartz.parkingsystem.model.dto.ParkingSessionSummaryDTO;
import com.github.felipeschwartz.parkingsystem.model.entity.ParkingSession;
import com.github.felipeschwartz.parkingsystem.model.entity.Payment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ParkingSessionSummaryMapperTest {

    private final ParkingSessionSummaryMapper mapper = new ParkingSessionSummaryMapperImpl();

    @Test
    void toDtoShouldExposeTheIdOfTheSessionPayment() {
        Payment payment = new Payment();
        payment.setId(9L);
        ParkingSession session = new ParkingSession();
        session.setId(4L);
        session.setPayment(payment);

        ParkingSessionSummaryDTO dto = mapper.toDTO(session);

        assertEquals(4L, dto.id());
        assertEquals(9L, dto.paymentId());
    }

    @Test
    void toDtoShouldLeavePaymentIdEmptyWhenThereIsNoPayment() {
        ParkingSession session = new ParkingSession();
        session.setId(4L);

        assertNull(mapper.toDTO(session).paymentId());
    }
}
