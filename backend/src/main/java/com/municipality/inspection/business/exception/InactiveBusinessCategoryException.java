package com.municipality.inspection.business.exception;

public class InactiveBusinessCategoryException extends RuntimeException {

    public InactiveBusinessCategoryException(Long categoryId) {
        super("Pasif kategori işletmeye atanamaz: " + categoryId);
    }
}
