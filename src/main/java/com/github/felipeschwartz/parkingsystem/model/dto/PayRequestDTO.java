package com.github.felipeschwartz.parkingsystem.model.dto;

import com.github.felipeschwartz.parkingsystem.model.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

public record PayRequestDTO(
        @NotNull PaymentMethod paymentMethod,
        String reference
) implements Serializable {
}
