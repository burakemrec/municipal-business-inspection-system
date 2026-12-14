package com.municipality.inspection.criterion.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionCriterionRequestValidationTests {

    private final Validator validator = Validation
            .buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void shouldRejectMissingRequiredFields() {
        CreateInspectionCriterionRequest request =
                new CreateInspectionCriterionRequest(
                        " ",
                        null,
                        null,
                        null,
                        null
                );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name", "weight", "displayOrder");
    }

    @Test
    void shouldRejectInvalidWeightAndNegativeDisplayOrder() {
        CreateInspectionCriterionRequest request =
                new CreateInspectionCriterionRequest(
                        "Hijyen",
                        null,
                        null,
                        new BigDecimal("0.001"),
                        -1
                );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("weight", "displayOrder");
    }

    @Test
    void shouldAcceptGlobalAndCategorySpecificRequests() {
        CreateInspectionCriterionRequest global =
                new CreateInspectionCriterionRequest(
                        "Hijyen",
                        null,
                        null,
                        new BigDecimal("1.50"),
                        0
                );
        CreateInspectionCriterionRequest categorySpecific =
                new CreateInspectionCriterionRequest(
                        "Mutfak",
                        null,
                        1L,
                        new BigDecimal("2.00"),
                        1
                );

        assertThat(validator.validate(global)).isEmpty();
        assertThat(validator.validate(categorySpecific)).isEmpty();
    }
}
