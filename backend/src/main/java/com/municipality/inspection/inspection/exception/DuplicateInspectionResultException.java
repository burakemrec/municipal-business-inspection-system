package com.municipality.inspection.inspection.exception;

public class DuplicateInspectionResultException extends RuntimeException {

    public DuplicateInspectionResultException(Long criterionId) {
        super("Aynı kriter denetime birden fazla eklenemez: " + criterionId);
    }
}
