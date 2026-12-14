package com.municipality.inspection.category.dto;

import java.time.Instant;

public record BusinessCategoryResponse(
        Long id,
        String name,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
