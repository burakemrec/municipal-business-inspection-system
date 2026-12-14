package com.municipality.inspection.scoring.provider.dto;

import java.math.BigDecimal;
import java.util.List;

public record InspectionAnalysisRequest(
        String businessName,
        BigDecimal deterministicScore,
        List<InspectionAnalysisItem> results
) {

    public InspectionAnalysisRequest {
        results = List.copyOf(results);
    }
}
