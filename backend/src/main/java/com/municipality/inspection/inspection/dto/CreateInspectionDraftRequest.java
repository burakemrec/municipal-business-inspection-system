package com.municipality.inspection.inspection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record CreateInspectionDraftRequest(
        @NotNull(message = "İşletme kimliği zorunludur")
        Long businessId,

        @NotNull(message = "Denetim tarihi zorunludur")
        Instant inspectionDate,

        @NotNull(message = "Denetim sonuçları zorunludur")
        List<@Valid InspectionResultRequest> results
) {
}
