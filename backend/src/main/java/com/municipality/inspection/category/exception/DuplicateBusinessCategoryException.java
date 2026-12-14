package com.municipality.inspection.category.exception;

public class DuplicateBusinessCategoryException extends RuntimeException {

    public DuplicateBusinessCategoryException() {
        super("Bu kategori adı zaten kullanılıyor");
    }
}
