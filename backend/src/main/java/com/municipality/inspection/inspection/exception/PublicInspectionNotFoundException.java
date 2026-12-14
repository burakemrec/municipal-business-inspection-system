package com.municipality.inspection.inspection.exception;

public class PublicInspectionNotFoundException extends RuntimeException {

    public PublicInspectionNotFoundException(Long businessId) {
        super("Completed inspection not found for business: " + businessId);
    }
}
