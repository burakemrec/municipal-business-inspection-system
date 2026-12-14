package com.municipality.inspection.category.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class BusinessCategoryTests {

    @Test
    void shouldNormalizeFieldsAndInitializeAuditTimestamps() {
        BusinessCategory category =
                new BusinessCategory("  Kafe  ", "  Yeme içme işletmeleri  ");

        category.onCreate();

        assertThat(category.getName()).isEqualTo("Kafe");
        assertThat(category.getDescription())
                .isEqualTo("Yeme içme işletmeleri");
        assertThat(category.isActive()).isTrue();
        assertThat(category.getCreatedAt()).isNotNull();
        assertThat(category.getUpdatedAt())
                .isEqualTo(category.getCreatedAt());
    }

    @Test
    void shouldUpdateAndDeactivateCategory() {
        BusinessCategory category =
                new BusinessCategory("Kafe", "Açıklama");

        category.update(" Restoran ", " ", true);
        category.deactivate();

        assertThat(category.getName()).isEqualTo("Restoran");
        assertThat(category.getDescription()).isNull();
        assertThat(category.isActive()).isFalse();
    }

    @Test
    void shouldRejectBlankName() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new BusinessCategory(" ", null));
    }
}
