package com.municipality.inspection.dashboard.dto;

public record UserDashboardMetrics(
        long total,
        long active,
        long citizens,
        long officers,
        long admins
) {
}
