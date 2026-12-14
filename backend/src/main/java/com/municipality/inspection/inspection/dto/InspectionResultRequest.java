package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InspectionResultRequest(
        @NotNull(message = "Kriter kimliği zorunludur")
        Long criterionId,

        @NotNull(message = "Kriter sonucu zorunludur")
        ResultStatus resultStatus,

        @Size(max = 2000, message = "Zabıta notu en fazla 2000 karakter olabilir")
        String officerNote,

        @Size(max = 1000, message = "Vatandaş notu en fazla 1000 karakter olabilir")
        String publicNote,

        @NotNull(message = "Public görünürlük bilgisi zorunludur")
        Boolean publicVisible
) {

    @AssertTrue(message = "Public sonuç için vatandaş notu zorunludur")
    public boolean isPublicVisibilityValid() {
        return !Boolean.TRUE.equals(publicVisible)
                || (publicNote != null && !publicNote.isBlank());
    }
}
