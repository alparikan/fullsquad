package com.fullsquad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FeatureRequest(@NotBlank @Size(max = 60) String name) {
}
