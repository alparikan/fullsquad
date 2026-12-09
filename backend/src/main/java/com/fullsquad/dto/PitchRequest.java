package com.fullsquad.dto;

import com.fullsquad.entity.PitchFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Set;

public record PitchRequest(
        @NotNull Long facilityId,
        @NotBlank @Size(max = 50) String name,
        @NotNull PitchFormat format,
        @NotNull @DecimalMin("0.0") BigDecimal pricePerHour,
        boolean active,
        Set<Long> featureIds) {
}
