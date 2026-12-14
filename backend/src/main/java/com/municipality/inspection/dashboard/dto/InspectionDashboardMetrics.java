package com.municipality.inspection.dashboard.dto;

import java.math.BigDecimal;

public record InspectionDashboardMetrics(
        long total,
        long drafts,
        long awaitingCompletion,
        long completed,
        long failed,
        long last30Days,
        BigDecimal averageCompletedScore
) {
}
