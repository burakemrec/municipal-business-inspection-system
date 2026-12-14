package com.municipality.inspection.inspection.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class PublicInspectionResponseTests {

    @Test
    void shouldNotExposeInternalInspectionFields() {
        Set<String> detailFields = fields(
                PublicInspectionDetailResponse.class
        );
        Set<String> resultFields = fields(
                PublicInspectionResultResponse.class
        );

        assertThat(detailFields)
                .doesNotContain(
                        "officerId",
                        "officerEmail",
                        "status",
                        "scoringStatus",
                        "version",
                        "createdAt",
                        "updatedAt"
                )
                .contains(
                        "businessName",
                        "totalScore",
                        "aiSummary",
                        "results"
                );
        assertThat(resultFields)
                .doesNotContain(
                        "officerNote",
                        "criterionId",
                        "criterionWeight"
                )
                .contains(
                        "criterionName",
                        "resultStatus",
                        "publicNote"
                );
    }

    private Set<String> fields(Class<?> recordType) {
        return Arrays.stream(recordType.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());
    }
}
