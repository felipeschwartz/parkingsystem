package com.github.felipeschwartz.parkingsystem.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

public record RefundRequestDTO(
        @NotBlank @Size(max = 255) String reason
) implements Serializable {
}
