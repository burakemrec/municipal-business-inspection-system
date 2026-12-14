package com.municipality.inspection.inspection.dto;

import com.municipality.inspection.inspection.entity.ResultStatus;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionResultRequestValidationTests {

    private final Validator validator = Validation
            .buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void shouldRejectMissingRequiredFields() {
        InspectionResultRequest request = new InspectionResultRequest(
                null,
                null,
                null,
                null,
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("criterionId", "resultStatus", "publicVisible");
    }

    @Test
    void shouldRequirePublicNoteForVisibleResult() {
        InspectionResultRequest request = new InspectionResultRequest(
                1L,
                ResultStatus.NON_COMPLIANT,
                "İç not",
                " ",
                true
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getMessage())
                .contains("Public sonuç için vatandaş notu zorunludur");
    }

    @Test
    void shouldAllowPrivateResultWithoutPublicNote() {
        InspectionResultRequest request = new InspectionResultRequest(
                1L,
                ResultStatus.COMPLIANT,
                null,
                null,
                false
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectNotesOverDatabaseLimits() {
        InspectionResultRequest request = new InspectionResultRequest(
                1L,
                ResultStatus.NON_COMPLIANT,
                "a".repeat(2001),
                "b".repeat(1001),
                true
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("officerNote", "publicNote");
    }
}
