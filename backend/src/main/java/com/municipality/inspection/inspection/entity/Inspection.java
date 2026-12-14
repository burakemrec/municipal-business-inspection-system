package com.municipality.inspection.inspection.entity;

import com.municipality.inspection.business.entity.Business;
import com.municipality.inspection.criterion.entity.InspectionCriterion;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "inspection")
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "officer_id", nullable = false)
    private User officer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InspectionStatus status = InspectionStatus.DRAFT;

    @Column(name = "inspection_date", nullable = false)
    private Instant inspectionDate;

    @Column(name = "total_score", precision = 4, scale = 2)
    private BigDecimal totalScore;

    @Column(name = "ai_summary", length = 1000)
    private String aiSummary;

    @Enumerated(EnumType.STRING)
    @Column(name = "scoring_status", nullable = false, length = 30)
    private ScoringStatus scoringStatus = ScoringStatus.NOT_REQUESTED;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "inspection",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<InspectionResult> results = new ArrayList<>();

    protected Inspection() {
        // JPA için gereklidir.
    }

    public Inspection(
            Business business,
            User officer,
            Instant inspectionDate) {
        this.business = Objects.requireNonNull(
                business,
                "business cannot be null"
        );
        this.officer = requireOfficer(officer);
        this.inspectionDate = Objects.requireNonNull(
                inspectionDate,
                "inspectionDate cannot be null"
        );
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    private static User requireOfficer(User user) {
        User officer = Objects.requireNonNull(user, "officer cannot be null");
        if (officer.getRole() != Role.OFFICER) {
            throw new IllegalArgumentException(
                    "inspection user must have OFFICER role"
            );
        }
        return officer;
    }

    public InspectionResult addResult(
            InspectionCriterion criterion,
            ResultStatus resultStatus,
            String officerNote,
            String publicNote,
            boolean publicVisible) {
        Objects.requireNonNull(criterion, "criterion cannot be null");
        if (results.stream().anyMatch(
                result -> sameCriterion(result.getCriterion(), criterion))) {
            throw new IllegalArgumentException(
                    "criterion already exists in inspection"
            );
        }
        InspectionResult result = new InspectionResult(
                this,
                criterion,
                resultStatus,
                officerNote,
                publicNote,
                publicVisible
        );
        results.add(result);
        return result;
    }

    public void removeResult(InspectionResult result) {
        if (results.remove(result)) {
            result.detachFromInspection();
        }
    }

    public void updateDraft(Instant inspectionDate) {
        if (status != InspectionStatus.DRAFT) {
            throw new IllegalStateException("only draft inspections can be updated");
        }
        this.inspectionDate = Objects.requireNonNull(
                inspectionDate,
                "inspectionDate cannot be null"
        );
    }

    public void submit(Instant submissionTime) {
        if (status != InspectionStatus.DRAFT) {
            throw new IllegalStateException("only draft inspections can be submitted");
        }
        if (results.isEmpty()) {
            throw new IllegalStateException(
                    "inspection must contain at least one result"
            );
        }
        status = InspectionStatus.SUBMITTED;
        submittedAt = Objects.requireNonNull(
                submissionTime,
                "submissionTime cannot be null"
        );
    }

    public void requestScoring() {
        if (status != InspectionStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "only submitted inspections can request scoring"
            );
        }
        status = InspectionStatus.SCORING_PENDING;
        scoringStatus = ScoringStatus.PENDING;
    }

    public void completeScoring(BigDecimal score, Instant completionTime) {
        completeScoring(score, null, completionTime);
    }

    public void completeScoring(
            BigDecimal score,
            String summary,
            Instant completionTime) {
        if (status != InspectionStatus.SCORING_PENDING
                || scoringStatus != ScoringStatus.PENDING) {
            throw new IllegalStateException(
                    "only pending inspections can complete scoring"
            );
        }
        BigDecimal validatedScore = Objects.requireNonNull(
                score,
                "score cannot be null"
        );
        if (validatedScore.compareTo(BigDecimal.ZERO) < 0
                || validatedScore.compareTo(BigDecimal.TEN) > 0) {
            throw new IllegalArgumentException(
                    "score must be between 0 and 10"
            );
        }
        totalScore = validatedScore;
        aiSummary = normalizeSummary(summary);
        status = InspectionStatus.COMPLETED;
        scoringStatus = ScoringStatus.COMPLETED;
        completedAt = Objects.requireNonNull(
                completionTime,
                "completionTime cannot be null"
        );
    }

    private static String normalizeSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return null;
        }
        String normalized = summary.trim();
        if (normalized.length() > 1000) {
            throw new IllegalArgumentException(
                    "AI summary cannot exceed 1000 characters"
            );
        }
        return normalized;
    }

    private static boolean sameCriterion(
            InspectionCriterion left,
            InspectionCriterion right) {
        if (left == right) {
            return true;
        }
        return left.getId() != null
                && left.getId().equals(right.getId());
    }

    public Long getId() {
        return id;
    }

    public Business getBusiness() {
        return business;
    }

    public User getOfficer() {
        return officer;
    }

    public InspectionStatus getStatus() {
        return status;
    }

    public Instant getInspectionDate() {
        return inspectionDate;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public String getAiSummary() {
        return aiSummary;
    }

    public ScoringStatus getScoringStatus() {
        return scoringStatus;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<InspectionResult> getResults() {
        return Collections.unmodifiableList(results);
    }
}
