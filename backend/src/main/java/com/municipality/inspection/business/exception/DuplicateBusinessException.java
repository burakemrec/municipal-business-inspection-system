package com.municipality.inspection.business.exception;

public class DuplicateBusinessException extends RuntimeException {

    public DuplicateBusinessException() {
        super("Aynı ad ve adres bilgilerine sahip işletme zaten mevcut");
    }
}
