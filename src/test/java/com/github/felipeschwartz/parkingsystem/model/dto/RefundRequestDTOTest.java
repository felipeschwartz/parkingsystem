package com.github.felipeschwartz.parkingsystem.model.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefundRequestDTOTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aReasonShouldBeRequired() {
        assertEquals(1, validator.validate(new RefundRequestDTO(null)).size());
        assertEquals(1, validator.validate(new RefundRequestDTO("   ")).size());
    }

    @Test
    void theReasonShouldFitTheColumn() {
        assertEquals(1, validator.validate(new RefundRequestDTO("x".repeat(256))).size());
        assertTrue(validator.validate(new RefundRequestDTO("x".repeat(255))).isEmpty());
    }
}
