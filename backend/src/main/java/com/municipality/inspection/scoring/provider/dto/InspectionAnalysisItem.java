package com.municipality.inspection.scoring.provider.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;

public record InspectionAnalysisItem(
        String criterionName,
        ResultStatus resultStatus,
        String publicNote
) {
}
