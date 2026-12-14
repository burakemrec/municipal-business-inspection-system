package com.municipality.inspection.category.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessCategoryRequestValidationTests {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptValidCreateRequest() {
        CreateBusinessCategoryRequest request =
                new CreateBusinessCategoryRequest(
                        "Kafe",
                        "Yeme içme işletmeleri"
                );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectInvalidUpdateRequest() {
        UpdateBusinessCategoryRequest request =
                new UpdateBusinessCategoryRequest(" ", "a".repeat(1001), null);

        Set<ConstraintViolation<UpdateBusinessCategoryRequest>> violations =
                validator.validate(request);

        assertThat(violations)
                .extracting(violation ->
                        violation.getPropertyPath().toString())
                .contains("name", "description", "active");
    }
}
