package com.municipality.inspection.criterion.entity;

import com.municipality.inspection.category.entity.BusinessCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InspectionCriterionTests {

    @Test
    void shouldCreateNormalizedGlobalCriterion() {
        InspectionCriterion criterion = new InspectionCriterion(
                "  Hijyen  ",
                "  Genel hijyen koşulları  ",
                null,
                new BigDecimal("2.50"),
                10
        );

        assertThat(criterion.getName()).isEqualTo("Hijyen");
        assertThat(criterion.getDescription())
                .isEqualTo("Genel hijyen koşulları");
        assertThat(criterion.getCategory()).isNull();
        assertThat(criterion.getWeight()).isEqualByComparingTo("2.50");
        assertThat(criterion.isActive()).isTrue();
    }

    @Test
    void shouldCreateCategorySpecificCriterion() {
        BusinessCategory category = new BusinessCategory("Kafe", null);

        InspectionCriterion criterion = new InspectionCriterion(
                "Mutfak",
                null,
                category,
                BigDecimal.ONE,
                0
        );

        assertThat(criterion.getCategory()).isSameAs(category);
    }

    @Test
    void shouldRejectInvalidWeightAndDisplayOrder() {
        assertThatThrownBy(() -> new InspectionCriterion(
                "Hijyen", null, null, BigDecimal.ZERO, 0
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new InspectionCriterion(
                "Hijyen", null, null, BigDecimal.ONE, -1
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldDeactivateWithoutDeleting() {
        InspectionCriterion criterion = new InspectionCriterion(
                "Hijyen", null, null, BigDecimal.ONE, 0
        );

        criterion.deactivate();

        assertThat(criterion.isActive()).isFalse();
    }
}
