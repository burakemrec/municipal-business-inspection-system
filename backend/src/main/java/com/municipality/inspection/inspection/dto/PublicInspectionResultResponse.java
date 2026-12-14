package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;

public record PublicInspectionResultResponse(
        String criterionName,
        ResultStatus resultStatus,
        String publicNote
) {
}
