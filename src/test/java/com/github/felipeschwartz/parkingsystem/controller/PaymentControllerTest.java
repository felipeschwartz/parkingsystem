package com.github.felipeschwartz.parkingsystem.controller;

import org.springframework.data.domain.PageImpl;
import com.github.felipeschwartz.parkingsystem.TestDtos;
import com.github.felipeschwartz.parkingsystem.controller.assembler.PaymentModelAssembler;
import com.github.felipeschwartz.parkingsystem.model.dto.PayRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PixChargeDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.RefundRequestDTO;
import com.github.felipeschwartz.parkingsystem.model.dto.PaymentDTO;
import com.github.felipeschwartz.parkingsystem.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PaymentControllerTest {

    private final PaymentService service = mock(PaymentService.class);
    private final MockMvc mvc = StandaloneMvc.of(new PaymentController(service, new PaymentModelAssembler()));
    private final PaymentDTO payment = TestDtos.payment(1L);


    @Test
    void findAllShouldReturnThePayments() throws Exception {
        when(service.findAll(0, 10)).thenReturn(new PageImpl<>(List.of(payment)));

        mvc.perform(get("/api/payment/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(1));
    }

    @Test
    void findByIdShouldReturnThePayment() throws Exception {
        when(service.findById(1L)).thenReturn(payment);

        mvc.perform(get("/api/payment/v1/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createShouldReturn201WithLocation() throws Exception {
        when(service.create(any(PaymentDTO.class))).thenReturn(payment);

        mvc.perform(post("/api/payment/v1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/payment/v1/1")));
    }

    @Test
    void updateShouldReturnTheUpdatedPayment() throws Exception {
        when(service.update(any(PaymentDTO.class))).thenReturn(payment);

        mvc.perform(put("/api/payment/v1/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void payShouldReturnThePaidPayment() throws Exception {
        when(service.pay(eq(1L), any(PayRequestDTO.class))).thenReturn(payment);

        mvc.perform(post("/api/payment/v1/1/pay").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentMethod\":\"PIX\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void pixShouldReturnTheChargeData() throws Exception {
        when(service.createPixCharge(1L)).thenReturn(new PixChargeDTO(1L, "ext-1",
                com.github.felipeschwartz.parkingsystem.service.gateway.ChargeStatus.PENDING, "code", "qr", null));

        mvc.perform(post("/api/payment/v1/1/pix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.externalId").value("ext-1"))
                .andExpect(jsonPath("$.pixCopyPaste").value("code"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void refundShouldReturnTheRefundedPayment() throws Exception {
        when(service.refund(eq(1L), any(RefundRequestDTO.class))).thenReturn(payment);

        mvc.perform(post("/api/payment/v1/1/refund").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"charged twice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        verify(service).refund(eq(1L), eq(new RefundRequestDTO("charged twice")));
    }

    @Test
    void findByContractShouldListThePayments() throws Exception {
        when(service.findByContract(7L)).thenReturn(List.of(payment));

        mvc.perform(get("/api/payment/v1/contract/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
