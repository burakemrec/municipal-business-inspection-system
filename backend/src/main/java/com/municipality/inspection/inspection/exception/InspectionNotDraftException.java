package com.municipality.inspection.inspection.exception;

public class InspectionNotDraftException extends RuntimeException {

    public InspectionNotDraftException(Long id) {
        super("Yalnızca taslak denetimler güncellenebilir: " + id);
    }
}
