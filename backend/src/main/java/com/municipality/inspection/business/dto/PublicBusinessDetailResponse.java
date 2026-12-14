package com.municipality.inspection.business.dto;

import java.math.BigDecimal;

public record PublicBusinessDetailResponse(
        Long id,
        String name,
        String description,
        String categoryName,
        String address,
        String district,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        String phone
) {
}
