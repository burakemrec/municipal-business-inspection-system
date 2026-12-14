package com.municipality.inspection.scoring.exception;

public class InspectionNotPendingScoringException extends RuntimeException {

    public InspectionNotPendingScoringException(Long inspectionId) {
        super("Denetim puanlama bekleyen durumda değil: " + inspectionId);
    }
}
