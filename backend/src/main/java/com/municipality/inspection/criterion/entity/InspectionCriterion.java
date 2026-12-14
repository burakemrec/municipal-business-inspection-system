package com.municipality.inspection.criterion.entity;

import com.municipality.inspection.category.entity.BusinessCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

@Entity
@Table(name = "inspection_criterion")
public class InspectionCriterion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private BusinessCategory category;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InspectionCriterion() {
        // JPA için gereklidir.
    }

    public InspectionCriterion(
            String name,
            String description,
            BusinessCategory category,
            BigDecimal weight,
            int displayOrder) {
        updateFields(name, description, category, weight, displayOrder);
    }

    public void update(
            String name,
            String description,
            BusinessCategory category,
            BigDecimal weight,
            int displayOrder,
            boolean active) {
        updateFields(name, description, category, weight, displayOrder);
        this.active = active;
    }

    public void deactivate() {
        active = false;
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

    private void updateFields(
            String name,
            String description,
            BusinessCategory category,
            BigDecimal weight,
            int displayOrder) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name cannot be blank");
        }
        if (weight == null || weight.signum() <= 0) {
            throw new IllegalArgumentException("weight must be positive");
        }
        if (displayOrder < 0) {
            throw new IllegalArgumentException("displayOrder cannot be negative");
        }
        this.name = name.trim();
        this.description = description == null || description.isBlank()
                ? null
                : description.trim();
        this.category = category;
        this.weight = weight;
        this.displayOrder = displayOrder;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BusinessCategory getCategory() {
        return category;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public boolean isActive() {
        return active;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
