package com.municipality.inspection.inspection.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionResultResponseTests {

    @Test
    void shouldExposeCriterionIdentityWithoutEntityReferences() {
        Set<String> components = Arrays
                .stream(InspectionResultResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());

        assertThat(components)
                .contains("criterionId", "criterionName", "resultStatus")
                .doesNotContain("criterion", "inspection");
    }
}
