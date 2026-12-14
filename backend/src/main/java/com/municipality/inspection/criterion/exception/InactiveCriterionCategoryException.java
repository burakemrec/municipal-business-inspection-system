package com.municipality.inspection.criterion.exception;

public class InactiveCriterionCategoryException extends RuntimeException {

    public InactiveCriterionCategoryException(Long categoryId) {
        super("Pasif kategori denetim kriterine atanamaz: " + categoryId);
    }
}
