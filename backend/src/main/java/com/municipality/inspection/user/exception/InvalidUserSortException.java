package com.municipality.inspection.user.exception;

public class InvalidUserSortException extends RuntimeException {

    public InvalidUserSortException(String sortBy) {
        super("Desteklenmeyen kullanıcı sıralama alanı: " + sortBy);
    }
}
