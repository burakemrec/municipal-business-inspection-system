package com.municipality.inspection.business.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessRequestValidationTests {

    private final Validator validator = Validation
            .buildDefaultValidatorFactory()
            .getValidator();

    @Test
    void shouldRejectBlankRequiredFieldsAndMissingCategory() {
        CreateBusinessRequest request = new CreateBusinessRequest(
                " ",
                null,
                null,
                "",
                " ",
                " ",
                null,
                null,
                null
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name", "categoryId", "address", "district", "city");
    }

    @Test
    void shouldRejectCoordinatesOutsideWorldBounds() {
        CreateBusinessRequest request = validRequest(
                new BigDecimal("91"),
                new BigDecimal("-181")
        );

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("latitude", "longitude");
    }

    @Test
    void shouldAcceptValidRequest() {
        assertThat(validator.validate(validRequest(
                new BigDecimal("40.990000"),
                new BigDecimal("29.030000")
        ))).isEmpty();
    }

    private CreateBusinessRequest validRequest(
            BigDecimal latitude,
            BigDecimal longitude) {
        return new CreateBusinessRequest(
                "Mavi Kafe",
                "Açıklama",
                1L,
                "Atatürk Caddesi 10",
                "Kadıköy",
                "İstanbul",
                latitude,
                longitude,
                "0212 000 00 00"
        );
    }
}
