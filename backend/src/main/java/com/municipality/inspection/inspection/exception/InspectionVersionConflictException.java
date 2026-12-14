package com.municipality.inspection.inspection.exception;

public class InspectionVersionConflictException extends RuntimeException {

    public InspectionVersionConflictException(Long id) {
        super("Denetim başka bir işlem tarafından güncellendi; sayfayı yenileyin: " + id);
    }
}
