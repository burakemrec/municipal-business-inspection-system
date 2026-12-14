package com.municipality.inspection.inspection.dto;

import java.math.BigDecimal;

public record AvailableInspectionCriterionResponse(
        Long id,
        String name,
        String description,
        BigDecimal weight,
        boolean global,
        int displayOrder
) {
}
