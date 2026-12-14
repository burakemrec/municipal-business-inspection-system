package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record InspectionResponse(
        Long id,
        Long businessId,
        String businessName,
        Long officerId,
        String officerEmail,
        InspectionStatus status,
        Instant inspectionDate,
        BigDecimal totalScore,
        String aiSummary,
        ScoringStatus scoringStatus,
        Instant submittedAt,
        Instant completedAt,
        long version,
        Instant createdAt,
        Instant updatedAt
) {
}
