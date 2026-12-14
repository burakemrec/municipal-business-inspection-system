package com.municipality.inspection.criterion.exception;

public class DuplicateInspectionCriterionException extends RuntimeException {

    public DuplicateInspectionCriterionException() {
        super("Aynı kapsamda bu ada sahip denetim kriteri zaten mevcut");
    }
}
