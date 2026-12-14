package com.municipality.inspection.criterion.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record InspectionCriterionResponse(
        Long id,
        String name,
        String description,
        Long categoryId,
        String categoryName,
        boolean global,
        BigDecimal weight,
        boolean active,
        int displayOrder,
        Instant createdAt,
        Instant updatedAt
) {
}
