package com.municipality.inspection.common.error;

import com.municipality.inspection.auth.exception.DuplicateEmailException;
import com.municipality.inspection.auth.exception.InvalidRefreshTokenException;
import com.municipality.inspection.business.exception.BusinessNotFoundException;
import com.municipality.inspection.business.exception.DuplicateBusinessException;
import com.municipality.inspection.business.exception.InactiveBusinessCategoryException;
import com.municipality.inspection.business.exception.InvalidBusinessSortException;
import com.municipality.inspection.category.exception.BusinessCategoryNotFoundException;
import com.municipality.inspection.category.exception.DuplicateBusinessCategoryException;
import com.municipality.inspection.category.exception.InvalidCategorySortException;
import com.municipality.inspection.criterion.exception.DuplicateInspectionCriterionException;
import com.municipality.inspection.criterion.exception.InactiveCriterionCategoryException;
import com.municipality.inspection.criterion.exception.InspectionCriterionNotFoundException;
import com.municipality.inspection.criterion.exception.InvalidCriterionSortException;
import com.municipality.inspection.inspection.exception.DuplicateInspectionResultException;
import com.municipality.inspection.inspection.exception.EmptyInspectionResultsException;
import com.municipality.inspection.inspection.exception.InspectionAccessDeniedException;
import com.municipality.inspection.inspection.exception.InspectionNotDraftException;
import com.municipality.inspection.inspection.exception.InspectionNotFoundException;
import com.municipality.inspection.inspection.exception.InspectionVersionConflictException;
import com.municipality.inspection.inspection.exception.InvalidInspectionCriterionException;
import com.municipality.inspection.inspection.exception.PublicInspectionNotFoundException;
import com.municipality.inspection.scoring.exception.NoApplicableInspectionResultException;
import com.municipality.inspection.scoring.exception.InspectionNotPendingScoringException;
import com.municipality.inspection.user.exception.InvalidUserSortException;
import com.municipality.inspection.user.exception.SelfAdminProtectionException;
import com.municipality.inspection.user.exception.UserNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
            InspectionNotFoundException.class,
            PublicInspectionNotFoundException.class
    })
    ResponseEntity<ApiError> handleInspectionNotFound(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(InspectionAccessDeniedException.class)
    ResponseEntity<ApiError> handleInspectionAccessDenied(
            InspectionAccessDeniedException exception,
            HttpServletRequest request) {
        return response(HttpStatus.FORBIDDEN, exception.getMessage(), request);
    }

    @ExceptionHandler({
            InspectionNotDraftException.class,
            InspectionVersionConflictException.class,
            DuplicateInspectionResultException.class,
            EmptyInspectionResultsException.class
    })
    ResponseEntity<ApiError> handleInspectionConflict(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidInspectionCriterionException.class)
    ResponseEntity<ApiError> handleInvalidInspectionCriterion(
            InvalidInspectionCriterionException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler({
            NoApplicableInspectionResultException.class,
            InspectionNotPendingScoringException.class
    })
    ResponseEntity<ApiError> handleNoApplicableResult(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateInspectionCriterionException.class)
    ResponseEntity<ApiError> handleDuplicateCriterion(
            DuplicateInspectionCriterionException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(InspectionCriterionNotFoundException.class)
    ResponseEntity<ApiError> handleCriterionNotFound(
            InspectionCriterionNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler({
            InvalidCriterionSortException.class,
            InactiveCriterionCategoryException.class
    })
    ResponseEntity<ApiError> handleInvalidCriterionRequest(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateBusinessException.class)
    ResponseEntity<ApiError> handleDuplicateBusiness(
            DuplicateBusinessException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessNotFoundException.class)
    ResponseEntity<ApiError> handleBusinessNotFound(
            BusinessNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler({
            InvalidBusinessSortException.class,
            InactiveBusinessCategoryException.class
    })
    ResponseEntity<ApiError> handleInvalidBusinessRequest(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateEmailException.class)
    ResponseEntity<ApiError> handleDuplicateEmail(
            DuplicateEmailException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<ApiError> handleUserNotFound(
            UserNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidUserSortException.class)
    ResponseEntity<ApiError> handleInvalidUserSort(
            InvalidUserSortException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler(SelfAdminProtectionException.class)
    ResponseEntity<ApiError> handleSelfAdminProtection(
            SelfAdminProtectionException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateBusinessCategoryException.class)
    ResponseEntity<ApiError> handleDuplicateCategory(
            DuplicateBusinessCategoryException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(BusinessCategoryNotFoundException.class)
    ResponseEntity<ApiError> handleCategoryNotFound(
            BusinessCategoryNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(InvalidCategorySortException.class)
    ResponseEntity<ApiError> handleInvalidCategorySort(
            InvalidCategorySortException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), request);
    }

    @ExceptionHandler({
            AuthenticationException.class,
            InvalidRefreshTokenException.class
    })
    ResponseEntity<ApiError> handleAuthentication(
            RuntimeException exception,
            HttpServletRequest request) {
        return response(
                HttpStatus.UNAUTHORIZED,
                "E-posta, parola veya token geçersiz",
                request
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage() == null
                                ? "Bu alan geçersiz"
                                : error.getDefaultMessage()
                )
        );
        return response(
                HttpStatus.BAD_REQUEST,
                "Lütfen hatalı alanları kontrol edin",
                request,
                fieldErrors
        );
    }

    private ResponseEntity<ApiError> response(
            HttpStatus status,
            String message,
            HttpServletRequest request) {
        return ResponseEntity.status(status).body(new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                Map.of()
        ));
    }

    private ResponseEntity<ApiError> response(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors) {
        return ResponseEntity.status(status).body(new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                Map.copyOf(fieldErrors)
        ));
    }
}
