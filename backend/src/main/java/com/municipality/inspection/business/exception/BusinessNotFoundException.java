package com.municipality.inspection.business.exception;

public class BusinessNotFoundException extends RuntimeException {

    public BusinessNotFoundException(Long id) {
        super("İşletme bulunamadı: " + id);
    }
}
