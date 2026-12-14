package com.municipality.inspection.inspection.exception;

public class InspectionNotFoundException extends RuntimeException {

    public InspectionNotFoundException(Long id) {
        super("Denetim bulunamadı: " + id);
    }
}
