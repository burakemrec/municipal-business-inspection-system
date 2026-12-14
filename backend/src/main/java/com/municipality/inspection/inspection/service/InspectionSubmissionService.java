package com.municipality.inspection.inspection.service;

import com.municipality.inspection.inspection.dto.InspectionResponse;
import com.municipality.inspection.inspection.dto.SubmitInspectionRequest;
import com.municipality.inspection.inspection.entity.Inspection;
import com.municipality.inspection.inspection.entity.InspectionStatus;
import com.municipality.inspection.inspection.exception.EmptyInspectionResultsException;
import com.municipality.inspection.inspection.exception.InspectionAccessDeniedException;
import com.municipality.inspection.inspection.exception.InspectionNotDraftException;
import com.municipality.inspection.inspection.exception.InspectionNotFoundException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.repository.InspectionRepository;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Profile("!test")
public class InspectionSubmissionService {

    private final InspectionRepository inspectionRepository;
    private final UserRepository userRepository;

    public InspectionSubmissionService(
            InspectionRepository inspectionRepository,
            UserRepository userRepository) {
        this.inspectionRepository = inspectionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public InspectionResponse submit(
            String officerEmail,
            Long inspectionId,
            SubmitInspectionRequest request) {
        requireActiveOfficer(officerEmail);
        Inspection inspection = inspectionRepository
                .findAggregateById(inspectionId)
                .orElseThrow(() -> new InspectionNotFoundException(inspectionId));

        requireOwner(inspection, officerEmail);
        if (inspection.getStatus() != InspectionStatus.DRAFT) {
            throw new InspectionNotDraftException(inspectionId);
        }
        if (inspection.getResults().isEmpty()) {
            throw new EmptyInspectionResultsException(inspectionId);
        }
        if (inspection.getVersion() != request.version()) {
            throw new InspectionVersionConflictException(inspectionId);
        }

        inspection.submit(Instant.now());
        inspection.requestScoring();

        try {
            return toResponse(inspectionRepository.saveAndFlush(inspection));
        } catch (OptimisticLockingFailureException exception) {
            throw new InspectionVersionConflictException(inspectionId);
        }
    }

    private void requireActiveOfficer(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(InspectionAccessDeniedException::new);
        if (!user.isActive() || user.getRole() != Role.OFFICER) {
            throw new InspectionAccessDeniedException();
        }
    }

    private void requireOwner(Inspection inspection, String email) {
        if (!inspection.getOfficer().getEmail().equalsIgnoreCase(email)) {
            throw new InspectionAccessDeniedException();
        }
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
