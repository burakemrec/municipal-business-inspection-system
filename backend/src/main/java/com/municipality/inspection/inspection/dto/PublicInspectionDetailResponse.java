package com.municipality.inspection.inspection.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PublicInspectionDetailResponse(
        Long id,
        Long businessId,
        String businessName,
        Instant inspectionDate,
        BigDecimal totalScore,
        String aiSummary,
        Instant completedAt,
        List<PublicInspectionResultResponse> results
) {

    public PublicInspectionDetailResponse {
        results = List.copyOf(results);
    }
}
