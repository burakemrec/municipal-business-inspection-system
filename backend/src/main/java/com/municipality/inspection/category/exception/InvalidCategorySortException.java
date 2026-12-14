package com.municipality.inspection.category.exception;

public class InvalidCategorySortException extends RuntimeException {

    public InvalidCategorySortException(String sortBy) {
        super("Desteklenmeyen kategori sıralama alanı: " + sortBy);
    }
}
