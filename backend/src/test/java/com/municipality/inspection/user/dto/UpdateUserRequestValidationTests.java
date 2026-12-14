package com.municipality.inspection.user.dto;

import com.municipality.inspection.user.entity.Role;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateUserRequestValidationTests {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptValidUpdate() {
        UpdateUserRequest request = new UpdateUserRequest(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                Role.OFFICER,
                true
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectInvalidUpdate() {
        UpdateUserRequest request = new UpdateUserRequest(
                " ",
                " ",
                "invalid-email",
                null,
                true
        );

        assertThat(validator.validate(request))
                .extracting(violation ->
                        violation.getPropertyPath().toString())
                .contains("firstName", "lastName", "email", "role");
    }
}
