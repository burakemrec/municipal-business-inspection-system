package com.municipality.inspection.category.exception;

public class BusinessCategoryNotFoundException extends RuntimeException {

    public BusinessCategoryNotFoundException(Long id) {
        super("İşletme kategorisi bulunamadı: " + id);
    }
}
