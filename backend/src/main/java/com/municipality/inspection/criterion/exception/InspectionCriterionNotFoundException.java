package com.municipality.inspection.criterion.exception;

public class InspectionCriterionNotFoundException extends RuntimeException {

    public InspectionCriterionNotFoundException(Long id) {
        super("Denetim kriteri bulunamadı: " + id);
    }
}
