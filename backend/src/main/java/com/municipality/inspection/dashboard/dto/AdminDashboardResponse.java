package com.municipality.inspection.dashboard.dto;

import java.time.Instant;

public record AdminDashboardResponse(
        Instant generatedAt,
        UserDashboardMetrics users,
        BusinessDashboardMetrics businesses,
        InspectionDashboardMetrics inspections
) {
}
