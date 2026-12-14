package com.municipality.inspection.inspection.service;

import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.dto.SubmitInspectionRequest;
import com.municipality.inspection.scoring.service.InspectionScoringService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!test")
public class InspectionCompletionService {

    private final InspectionSubmissionService submissionService;
    private final InspectionScoringService scoringService;

    public InspectionCompletionService(
            InspectionSubmissionService submissionService,
            InspectionScoringService scoringService) {
        this.submissionService = submissionService;
        this.scoringService = scoringService;
    }

    public InspectionResponse complete(
            String officerEmail,
            Long inspectionId,
            SubmitInspectionRequest request) {
        submissionService.submit(officerEmail, inspectionId, request);
        return scoringService.scorePending(inspectionId);
    }
}
