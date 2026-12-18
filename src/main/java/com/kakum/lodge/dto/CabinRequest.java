package com.kakum.lodge.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * A cabin, as the client sends it.
 *
 * @param name what the lodge calls the cabin
 * @param sleeps how many people it sleeps
 * @param nightlyRate the standard price of one night
 */
public record CabinRequest(
    @NotBlank String name,
    @Min(1) int sleeps,
    @NotNull @DecimalMin("0.00") BigDecimal nightlyRate) {}
