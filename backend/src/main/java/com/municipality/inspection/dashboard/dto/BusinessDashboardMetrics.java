package com.municipality.inspection.dashboard.dto;

public record BusinessDashboardMetrics(
        long totalBusinesses,
        long activeBusinesses,
        long totalCategories,
        long activeCategories
) {
}
