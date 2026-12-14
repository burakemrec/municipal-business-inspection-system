package com.municipality.inspection.business.dto;

public record PublicBusinessSummaryResponse(
        Long id,
        String name,
        String categoryName,
        String district,
        String city
) {
}
