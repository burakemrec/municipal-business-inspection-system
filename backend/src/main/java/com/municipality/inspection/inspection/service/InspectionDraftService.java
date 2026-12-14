package com.municipality.inspection.inspection.service;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.repository.BusinessRepository;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.criterion.repository.InspectionCriterionRepository;
import com.municipality.inspection.inspection.dto.CreateInspectionDraftRequest;
import com.municipality.inspection.inspection.dto.AvailableInspectionCriterionResponse;
import com.municipality.inspection.inspection.dto.InspectionDraftResponse;
import com.municipality.inspection.inspection.dto.InspectionResultRequest;
import com.municipality.inspection.inspection.dto.InspectionResultResponse;
import com.municipality.inspection.inspection.dto.UpdateInspectionDraftRequest;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionResult;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.exception.DuplicateInspectionResultException;
import com.municipality.inspection.inspection.exception.InspectionAccessDeniedException;
import com.municipality.inspection.inspection.exception.InspectionNotDraftException;
import com.municipality.inspection.inspection.exception.InspectionNotFoundException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.exception.InvalidInspectionCriterionException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Profile("!test")
public class InspectionDraftService {

    private final InspectionRepository inspectionRepository;
    private final BusinessRepository businessRepository;
    private final InspectionCriterionRepository criterionRepository;
    private final UserRepository userRepository;

    public InspectionDraftService(
            InspectionRepository inspectionRepository,
            BusinessRepository businessRepository,
            InspectionCriterionRepository criterionRepository,
            UserRepository userRepository) {
        this.inspectionRepository = inspectionRepository;
        this.businessRepository = businessRepository;
        this.criterionRepository = criterionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public InspectionDraftResponse create(
            String officerEmail,
            CreateInspectionDraftRequest request) {
        User officer = requireActiveOfficer(officerEmail);
        Business business = businessRepository.findPublicById(request.businessId())
                .orElseThrow(() -> new BusinessNotFoundException(request.businessId()));
        Map<Long, InspectionCriterion> criteria = loadAndValidateCriteria(
                business,
                request.results()
        );

        Inspection inspection = new Inspection(
                business,
                officer,
                request.inspectionDate()
        );
        replaceResults(inspection, request.results(), criteria);
        return toResponse(inspectionRepository.saveAndFlush(inspection));
    }

    @Transactional(readOnly = true)
    public InspectionDraftResponse getOwn(String officerEmail, Long inspectionId) {
        Inspection inspection = findDetailed(inspectionId);
        requireOwner(inspection, officerEmail);
        return toResponse(inspection);
    }

    @Transactional(readOnly = true)
    public List<AvailableInspectionCriterionResponse> availableCriteria(
            String officerEmail,
            Long businessId) {
        requireActiveOfficer(officerEmail);
        Business business = businessRepository.findPublicById(businessId)
                .orElseThrow(() -> new BusinessNotFoundException(businessId));
        return criterionRepository
                .findAvailableForCategory(business.getCategory().getId())
                .stream()
                .map(criterion -> new AvailableInspectionCriterionResponse(
                        criterion.getId(),
                        criterion.getName(),
                        criterion.getDescription(),
                        criterion.getWeight(),
                        criterion.getCategory() == null,
                        criterion.getDisplayOrder()
                ))
                .toList();
    }

    @Transactional
    public InspectionDraftResponse update(
            String officerEmail,
            Long inspectionId,
            UpdateInspectionDraftRequest request) {
        Inspection inspection = findDetailed(inspectionId);
        requireOwner(inspection, officerEmail);
        if (inspection.getStatus() != InspectionStatus.DRAFT) {
            throw new InspectionNotDraftException(inspectionId);
        }
        if (inspection.getVersion() != request.version()) {
            throw new InspectionVersionConflictException(inspectionId);
        }

        Map<Long, InspectionCriterion> criteria = loadAndValidateCriteria(
                inspection.getBusiness(),
                request.results()
        );
        inspection.updateDraft(request.inspectionDate());
        synchronizeResults(inspection, request.results(), criteria);

        try {
            return toResponse(inspectionRepository.saveAndFlush(inspection));
        } catch (OptimisticLockingFailureException exception) {
            throw new InspectionVersionConflictException(inspectionId);
        }
    }

    private User requireActiveOfficer(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InspectionAccessDeniedException::new);
        if (!user.isActive() || user.getRole() != Role.OFFICER) {
            throw new InspectionAccessDeniedException();
        }
        return user;
    }

    private Inspection findDetailed(Long inspectionId) {
        return inspectionRepository.findAggregateById(inspectionId)
                .orElseThrow(() -> new InspectionNotFoundException(inspectionId));
    }

    private void requireOwner(Inspection inspection, String email) {
        if (!inspection.getOfficer().getEmail().equalsIgnoreCase(email)) {
            throw new InspectionAccessDeniedException();
        }
    }

    private Map<Long, InspectionCriterion> loadAndValidateCriteria(
            Business business,
            List<InspectionResultRequest> requests) {
        Set<Long> criterionIds = new HashSet<>();
        for (InspectionResultRequest request : requests) {
            if (!criterionIds.add(request.criterionId())) {
                throw new DuplicateInspectionResultException(request.criterionId());
            }
        }

        Map<Long, InspectionCriterion> criteria = new HashMap<>();
        criterionRepository.findAllById(criterionIds)
                .forEach(criterion -> criteria.put(criterion.getId(), criterion));

        for (Long criterionId : criterionIds) {
            InspectionCriterion criterion = criteria.get(criterionId);
            if (criterion == null) {
                throw new InvalidInspectionCriterionException(
                        "Denetim kriteri bulunamadı: " + criterionId
                );
            }
            validateCriterionScope(business, criterion);
        }
        return criteria;
    }

    private void validateCriterionScope(
            Business business,
            InspectionCriterion criterion) {
        if (!criterion.isActive()) {
            throw new InvalidInspectionCriterionException(
                    "Pasif kriter denetime eklenemez: " + criterion.getId()
            );
        }
        if (criterion.getCategory() != null
                && !criterion.getCategory().getId()
                .equals(business.getCategory().getId())) {
            throw new InvalidInspectionCriterionException(
                    "Kriter işletmenin kategorisine uygun değil: " + criterion.getId()
            );
        }
    }

    private void replaceResults(
            Inspection inspection,
            List<InspectionResultRequest> requests,
            Map<Long, InspectionCriterion> criteria) {
        for (InspectionResultRequest request : requests) {
            inspection.addResult(
                    criteria.get(request.criterionId()),
                    request.resultStatus(),
                    request.officerNote(),
                    request.publicNote(),
                    Boolean.TRUE.equals(request.publicVisible())
            );
        }
    }

    private void synchronizeResults(
            Inspection inspection,
            List<InspectionResultRequest> requests,
            Map<Long, InspectionCriterion> criteria) {
        Map<Long, InspectionResult> existingResults = new HashMap<>();
        inspection.getResults().forEach(result ->
                existingResults.put(result.getCriterion().getId(), result));

        for (InspectionResultRequest request : requests) {
            InspectionResult existing = existingResults.remove(
                    request.criterionId()
            );
            if (existing == null) {
                inspection.addResult(
                        criteria.get(request.criterionId()),
                        request.resultStatus(),
                        request.officerNote(),
                        request.publicNote(),
                        Boolean.TRUE.equals(request.publicVisible())
                );
            } else {
                existing.update(
                        request.resultStatus(),
                        request.officerNote(),
                        request.publicNote(),
                        Boolean.TRUE.equals(request.publicVisible())
                );
            }
        }
        existingResults.values().forEach(inspection::removeResult);
    }

    private InspectionDraftResponse toResponse(Inspection inspection) {
        List<InspectionResultResponse> results = inspection.getResults()
                .stream()
                .map(this::toResultResponse)
                .toList();
        return new InspectionDraftResponse(
                inspection.getId(),
                inspection.getBusiness().getId(),
                inspection.getBusiness().getName(),
                inspection.getOfficer().getId(),
                inspection.getOfficer().getEmail(),
                inspection.getStatus(),
                inspection.getInspectionDate(),
                inspection.getScoringStatus(),
                inspection.getVersion(),
                inspection.getCreatedAt(),
                inspection.getUpdatedAt(),
                results
        );
    }

    private InspectionResultResponse toResultResponse(InspectionResult result) {
        return new InspectionResultResponse(
                result.getId(),
                result.getCriterion().getId(),
                result.getCriterion().getName(),
                result.getResultStatus(),
                result.getOfficerNote(),
                result.getPublicNote(),
                result.isPublicVisible(),
                result.getCreatedAt(),
                result.getUpdatedAt()
        );
    }
}
