package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionDraftRequestValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void shouldValidateNestedResultRequest() {
        CreateInspectionDraftRequest request = new CreateInspectionDraftRequest(
                1L,
                Instant.now(),
                List.of(new InspectionResultRequest(
                        10L,
                        ResultStatus.COMPLIANT,
                        null,
                        null,
                        true
                ))
        );

        assertThat(validator.validate(request))
                .anyMatch(violation -> violation.getMessage()
                        .equals("Public sonuç için vatandaş notu zorunludur"));
    }

    @Test
    void shouldRequireVersionOnUpdate() {
        UpdateInspectionDraftRequest request = new UpdateInspectionDraftRequest(
                Instant.now(),
                null,
                List.of()
        );

        assertThat(validator.validate(request))
                .anyMatch(violation -> violation.getMessage()
                        .equals("Sürüm bilgisi zorunludur"));
    }

    @Test
    void shouldAllowEmptyResultListForIncompleteDraft() {
        CreateInspectionDraftRequest request = new CreateInspectionDraftRequest(
                1L,
                Instant.now(),
                List.of()
        );

        assertThat(validator.validate(request)).isEmpty();
    }
}
