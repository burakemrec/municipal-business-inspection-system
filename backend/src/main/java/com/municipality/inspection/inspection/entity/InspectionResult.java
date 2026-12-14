package com.municipality.inspection.inspection.entity;

import com.municipality.inspection.criterion.entity.InspectionCriterion;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "inspection_result")
public class InspectionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inspection_id", nullable = false)
    private Inspection inspection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criterion_id", nullable = false)
    private InspectionCriterion criterion;

    @Enumerated(EnumType.STRING)
    @Column(name = "result_status", nullable = false, length = 30)
    private ResultStatus resultStatus;

    @Column(name = "officer_note", length = 2000)
    private String officerNote;

    @Column(name = "public_note", length = 1000)
    private String publicNote;

    @Column(name = "public_visible", nullable = false)
    private boolean publicVisible;

    @Column(
            name = "criterion_weight",
            nullable = false,
            precision = 6,
            scale = 2
    )
    private BigDecimal criterionWeight;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InspectionResult() {
        // JPA için gereklidir.
    }

    InspectionResult(
            Inspection inspection,
            InspectionCriterion criterion,
            ResultStatus resultStatus,
            String officerNote,
            String publicNote,
            boolean publicVisible) {
        this.inspection = Objects.requireNonNull(
                inspection,
                "inspection cannot be null"
        );
        this.criterion = Objects.requireNonNull(
                criterion,
                "criterion cannot be null"
        );
        this.criterionWeight = criterion.getWeight();
        update(resultStatus, officerNote, publicNote, publicVisible);
    }

    public void update(
            ResultStatus resultStatus,
            String officerNote,
            String publicNote,
            boolean publicVisible) {
        String normalizedPublicNote = optional(publicNote);
        if (publicVisible && normalizedPublicNote == null) {
            throw new IllegalArgumentException(
                    "public note is required when result is public"
            );
        }
        this.resultStatus = Objects.requireNonNull(
                resultStatus,
                "resultStatus cannot be null"
        );
        this.officerNote = optional(officerNote);
        this.publicNote = normalizedPublicNote;
        this.publicVisible = publicVisible;
    }

    void detachFromInspection() {
        inspection = null;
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

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Long getId() {
        return id;
    }

    public Inspection getInspection() {
        return inspection;
    }

    public InspectionCriterion getCriterion() {
        return criterion;
    }

    public ResultStatus getResultStatus() {
        return resultStatus;
    }

    public String getOfficerNote() {
        return officerNote;
    }

    public String getPublicNote() {
        return publicNote;
    }

    public boolean isPublicVisible() {
        return publicVisible;
    }

    public BigDecimal getCriterionWeight() {
        return criterionWeight;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
