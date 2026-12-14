package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;

import java.time.Instant;
import java.util.List;

public record InspectionDraftResponse(
        Long id,
        Long businessId,
        String businessName,
        Long officerId,
        String officerEmail,
        InspectionStatus status,
        Instant inspectionDate,
        ScoringStatus scoringStatus,
        long version,
        Instant createdAt,
        Instant updatedAt,
        List<InspectionResultResponse> results
) {
}
