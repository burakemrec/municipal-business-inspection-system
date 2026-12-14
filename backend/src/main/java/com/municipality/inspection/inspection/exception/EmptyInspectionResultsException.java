package com.municipality.inspection.inspection.exception;

public class EmptyInspectionResultsException extends RuntimeException {

    public EmptyInspectionResultsException(Long inspectionId) {
        super("Sonuç içermeyen denetim gönderilemez: " + inspectionId);
    }
}
