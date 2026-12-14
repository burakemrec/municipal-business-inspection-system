package com.municipality.inspection.inspection.exception;

public class InspectionAccessDeniedException extends RuntimeException {

    public InspectionAccessDeniedException() {
        super("Bu denetim üzerinde işlem yapma yetkiniz yok");
    }
}
