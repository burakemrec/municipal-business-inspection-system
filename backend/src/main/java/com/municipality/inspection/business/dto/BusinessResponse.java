package com.municipality.inspection.business.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record BusinessResponse(
        Long id,
        String name,
        String description,
        Long categoryId,
        String categoryName,
        String address,
        String district,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
