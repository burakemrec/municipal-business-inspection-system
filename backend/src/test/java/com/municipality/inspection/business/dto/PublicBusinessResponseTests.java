package com.municipality.inspection.business.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class PublicBusinessResponseTests {

    @Test
    void summaryShouldExposeOnlyPublicListFields() {
        assertThat(componentNames(PublicBusinessSummaryResponse.class))
                .containsExactlyInAnyOrder(
                        "id",
                        "name",
                        "categoryName",
                        "district",
                        "city"
                );
    }

    @Test
    void detailShouldNotExposeManagementOrAuditFields() {
        assertThat(componentNames(PublicBusinessDetailResponse.class))
                .doesNotContain(
                        "active",
                        "createdAt",
                        "updatedAt",
                        "categoryId"
                );
    }

    private Set<String> componentNames(Class<?> recordType) {
        return Arrays.stream(recordType.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());
    }
}
