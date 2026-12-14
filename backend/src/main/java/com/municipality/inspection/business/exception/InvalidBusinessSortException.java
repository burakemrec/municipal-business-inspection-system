package com.municipality.inspection.business.exception;

public class InvalidBusinessSortException extends RuntimeException {

    public InvalidBusinessSortException(String sortBy) {
        super("Desteklenmeyen işletme sıralama alanı: " + sortBy);
    }
}
