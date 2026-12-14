package com.municipality.inspection.criterion.exception;

public class InvalidCriterionSortException extends RuntimeException {

    public InvalidCriterionSortException(String sortBy) {
        super("Desteklenmeyen kriter sıralama alanı: " + sortBy);
    }
}
