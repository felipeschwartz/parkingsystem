package com.github.felipeschwartz.parkingsystem.model.dto;

import com.github.felipeschwartz.parkingsystem.model.enums.PaymentMethod;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayRequestDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void paymentMethodIsRequired() {
        var violations = validator.validate(new PayRequestDTO(null, null));

        assertEquals(1, violations.size());
        assertEquals("paymentMethod", violations.iterator().next().getPropertyPath().toString());
    }

    @Test
    void validRequestHasNoViolations() {
        assertTrue(validator.validate(new PayRequestDTO(PaymentMethod.PIX, "TX-1")).isEmpty());
    }
}
