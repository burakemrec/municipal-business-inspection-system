package com.municipality.inspection.user.dto;

import com.municipality.inspection.user.entity.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CreateUserRequestValidationTests {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptValidRequest() {
        CreateUserRequest request = new CreateUserRequest(
                "Ayşe",
                "Yılmaz",
                "ayse.yilmaz@example.com",
                "StrongPassword123!",
                Role.OFFICER
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void shouldRejectInvalidRequest() {
        CreateUserRequest request = new CreateUserRequest(
                " ",
                " ",
                "invalid-email",
                "short",
                null
        );

        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);

        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("firstName", "lastName", "email", "password", "role");
    }
}
