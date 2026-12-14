package com.municipality.inspection.scoring.exception;

public class NoApplicableInspectionResultException extends RuntimeException {

    public NoApplicableInspectionResultException(Long inspectionId) {
        super("Puanlanabilir kriter sonucu bulunamadı: " + inspectionId);
    }
}
