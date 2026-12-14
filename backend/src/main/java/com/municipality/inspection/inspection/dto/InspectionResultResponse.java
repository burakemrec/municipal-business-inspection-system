package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;

import java.time.Instant;

public record InspectionResultResponse(
        Long id,
        Long criterionId,
        String criterionName,
        ResultStatus resultStatus,
        String officerNote,
        String publicNote,
        boolean publicVisible,
        Instant createdAt,
        Instant updatedAt
) {
}
