package com.municipality.inspection.scoring.service;

import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.exception.InspectionNotFoundException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.scoring.exception.InspectionNotPendingScoringException;
import com.municipality.inspection.scoring.provider.InspectionAnalysisProvider;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisItem;
import com.municipality.inspection.scoring.provider.dto.InspectionAnalysisRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@Profile("!test")
public class InspectionScoringService {

    private final InspectionRepository inspectionRepository;
    private final DeterministicScoreCalculator scoreCalculator;
    private final InspectionAnalysisProvider analysisProvider;

    public InspectionScoringService(
            InspectionRepository inspectionRepository,
            DeterministicScoreCalculator scoreCalculator,
            InspectionAnalysisProvider analysisProvider) {
        this.inspectionRepository = inspectionRepository;
        this.scoreCalculator = scoreCalculator;
        this.analysisProvider = analysisProvider;
    }

    @Transactional
    public InspectionResponse scorePending(Long inspectionId) {
        Inspection inspection = inspectionRepository
                .findAggregateById(inspectionId)
                .orElseThrow(() -> new InspectionNotFoundException(inspectionId));
        if (inspection.getStatus() != InspectionStatus.SCORING_PENDING
                || inspection.getScoringStatus() != ScoringStatus.PENDING) {
            throw new InspectionNotPendingScoringException(inspectionId);
        }

        BigDecimal score = scoreCalculator.calculate(
                inspection.getId(),
                inspection.getResults()
        );
        String summary = analysisProvider.generateSummary(
                toAnalysisRequest(inspection, score)
        );
        inspection.completeScoring(score, summary, Instant.now());

        try {
            return toResponse(inspectionRepository.saveAndFlush(inspection));
        } catch (OptimisticLockingFailureException exception) {
            throw new InspectionVersionConflictException(inspectionId);
        }
    }

    private InspectionAnalysisRequest toAnalysisRequest(
            Inspection inspection,
            BigDecimal score) {
        return new InspectionAnalysisRequest(
                inspection.getBusiness().getName(),
                score,
                inspection.getResults().stream()
                        .map(result -> new InspectionAnalysisItem(
                                result.getCriterion().getName(),
                                result.getResultStatus(),
                                result.getPublicNote()
                        ))
                        .toList()
        );
    }

    private InspectionResponse toResponse(Inspection inspection) {
        return new InspectionResponse(
                inspection.getId(),
                inspection.getBusiness().getId(),
                inspection.getBusiness().getName(),
                inspection.getOfficer().getId(),
                inspection.getOfficer().getEmail(),
                inspection.getStatus(),
                inspection.getInspectionDate(),
                inspection.getTotalScore(),
                inspection.getAiSummary(),
                inspection.getScoringStatus(),
                inspection.getSubmittedAt(),
                inspection.getCompletedAt(),
                inspection.getVersion(),
                inspection.getCreatedAt(),
                inspection.getUpdatedAt()
        );
    }
}
