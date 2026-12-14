package com.municipality.inspection.business.entity;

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
@Table(name = "business")
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private BusinessCategory category;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(length = 30)
    private String phone;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Business() {
        // JPA için gereklidir.
    }

    public Business(
            String name,
            String description,
            BusinessCategory category,
            String address,
            String district,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String phone) {
        updateFields(
                name,
                description,
                category,
                address,
                district,
                city,
                latitude,
                longitude,
                phone
        );
    }

    public void update(
            String name,
            String description,
            BusinessCategory category,
            String address,
            String district,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String phone,
            boolean active) {
        updateFields(
                name,
                description,
                category,
                address,
                district,
                city,
                latitude,
                longitude,
                phone
        );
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
            String address,
            String district,
            String city,
            BigDecimal latitude,
            BigDecimal longitude,
            String phone) {
        this.name = required(name, "name");
        this.description = optional(description);
        this.category = java.util.Objects.requireNonNull(category, "category");
        this.address = required(address, "address");
        this.district = required(district, "district");
        this.city = required(city, "city");
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = optional(phone);
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return value.trim();
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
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

    public String getAddress() {
        return address;
    }

    public String getDistrict() {
        return district;
    }

    public String getCity() {
        return city;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
