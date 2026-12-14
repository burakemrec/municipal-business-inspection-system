package com.municipality.inspection.inspection.service;

import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionDetailResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionResultResponse;
import com.municipality.inspection.inspection.dto.PublicInspectionSummaryResponse;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionResult;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.entity.ScoringStatus;
import com.municipality.inspection.inspection.exception.PublicInspectionNotFoundException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;

@Service
@Profile("!test")
public class PublicInspectionService {

    private final BusinessRepository businessRepository;
    private final InspectionRepository inspectionRepository;

    public PublicInspectionService(
            BusinessRepository businessRepository,
            InspectionRepository inspectionRepository) {
        this.businessRepository = businessRepository;
        this.inspectionRepository = inspectionRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicInspectionSummaryResponse> history(
            Long businessId,
            int page,
            int size) {
        requirePublicBusiness(businessId);
        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("completedAt"),
                        Sort.Order.desc("id")
                )
        );
        Page<PublicInspectionSummaryResponse> inspections =
                inspectionRepository
                        .findByBusinessIdAndStatusAndScoringStatus(
                                businessId,
                                InspectionStatus.COMPLETED,
                                ScoringStatus.COMPLETED,
                                pageable
                        )
                        .map(this::toSummary);
        return PageResponse.from(inspections);
    }

    @Transactional(readOnly = true)
    public PublicInspectionDetailResponse latest(Long businessId) {
        requirePublicBusiness(businessId);
        Inspection inspection = inspectionRepository
                .findFirstByBusinessIdAndStatusAndScoringStatusOrderByCompletedAtDescIdDesc(
                        businessId,
                        InspectionStatus.COMPLETED,
                        ScoringStatus.COMPLETED
                )
                .orElseThrow(() ->
                        new PublicInspectionNotFoundException(businessId));
        return toDetail(inspection);
    }

    private void requirePublicBusiness(Long businessId) {
        if (businessRepository.findPublicById(businessId).isEmpty()) {
            throw new BusinessNotFoundException(businessId);
        }
    }

    private PublicInspectionSummaryResponse toSummary(
            Inspection inspection) {
        return new PublicInspectionSummaryResponse(
                inspection.getId(),
                inspection.getInspectionDate(),
                inspection.getTotalScore(),
                inspection.getAiSummary(),
                inspection.getCompletedAt()
        );
    }

    private PublicInspectionDetailResponse toDetail(
            Inspection inspection) {
        return new PublicInspectionDetailResponse(
                inspection.getId(),
                inspection.getBusiness().getId(),
                inspection.getBusiness().getName(),
                inspection.getInspectionDate(),
                inspection.getTotalScore(),
                inspection.getAiSummary(),
                inspection.getCompletedAt(),
                inspection.getResults().stream()
                        .filter(result -> result.isPublicVisible())
                        .sorted(Comparator
                                .<InspectionResult>comparingInt(result -> result
                                        .getCriterion()
                                        .getDisplayOrder())
                                .thenComparing(result -> result
                                        .getCriterion()
                                        .getName()))
                        .map(result -> new PublicInspectionResultResponse(
                                result.getCriterion().getName(),
                                result.getResultStatus(),
                                result.getPublicNote()
                        ))
                        .toList()
        );
    }
}
