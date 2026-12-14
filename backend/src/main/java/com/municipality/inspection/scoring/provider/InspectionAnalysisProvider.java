package com.municipality.inspection.scoring.provider;

import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;

public interface InspectionAnalysisProvider {

    String generateSummary(InspectionAnalysisRequest request);
}
