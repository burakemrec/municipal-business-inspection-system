package com.municipality.inspection.inspection.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubmitInspectionRequestValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void shouldRequireVersion() {
        assertThat(validator.validate(new SubmitInspectionRequest(null)))
                .anyMatch(violation -> violation.getMessage()
                        .equals("Sürüm bilgisi zorunludur"));
    }

    @Test
    void shouldRejectNegativeVersion() {
        assertThat(validator.validate(new SubmitInspectionRequest(-1L)))
                .anyMatch(violation -> violation.getMessage()
                        .equals("Sürüm bilgisi negatif olamaz"));
    }

    @Test
    void shouldAcceptZeroVersion() {
        assertThat(validator.validate(new SubmitInspectionRequest(0L))).isEmpty();
    }
}
