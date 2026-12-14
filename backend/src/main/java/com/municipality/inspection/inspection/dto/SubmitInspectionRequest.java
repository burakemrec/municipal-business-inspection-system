package com.municipality.inspection.inspection.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SubmitInspectionRequest(
        @NotNull(message = "Sürüm bilgisi zorunludur")
        @PositiveOrZero(message = "Sürüm bilgisi negatif olamaz")
        Long version
) {
}
