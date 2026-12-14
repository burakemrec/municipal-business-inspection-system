package com.municipality.inspection.inspection.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PublicInspectionSummaryResponse(
        Long id,
        Instant inspectionDate,
        BigDecimal totalScore,
        String aiSummary,
        Instant completedAt
) {
}
