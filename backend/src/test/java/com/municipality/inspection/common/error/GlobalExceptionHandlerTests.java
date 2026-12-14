package com.municipality.inspection.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void shouldReturnAllValidationErrorsByField() throws Exception {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "loginRequest");
        bindingResult.addError(new FieldError(
                "loginRequest",
                "email",
                "Geçerli bir e-posta adresi girilmelidir"
        ));
        bindingResult.addError(new FieldError(
                "loginRequest",
                "password",
                "Parola boş olamaz"
        ));
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTests.class
                        .getDeclaredMethod("validationTarget", Object.class),
                0
        );
        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(parameter, bindingResult);
        MockHttpServletRequest request = new MockHttpServletRequest(
                "POST",
                "/api/auth/login"
        );

        ResponseEntity<ApiError> response =
                handler.handleValidation(exception, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
                .isEqualTo("Lütfen hatalı alanları kontrol edin");
        assertThat(response.getBody().fieldErrors())
                .containsEntry("email",
                        "Geçerli bir e-posta adresi girilmelidir")
                .containsEntry("password", "Parola boş olamaz");
    }

    @SuppressWarnings("unused")
    private void validationTarget(Object request) {
    }
}
