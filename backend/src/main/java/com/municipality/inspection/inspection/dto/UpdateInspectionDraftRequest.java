package com.municipality.inspection.inspection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Instant;
import java.util.List;

public record UpdateInspectionDraftRequest(
        @NotNull(message = "Denetim tarihi zorunludur")
        Instant inspectionDate,

        @NotNull(message = "Sürüm bilgisi zorunludur")
        @PositiveOrZero(message = "Sürüm bilgisi negatif olamaz")
        Long version,

        @NotNull(message = "Denetim sonuçları zorunludur")
        List<@Valid InspectionResultRequest> results
) {
}
