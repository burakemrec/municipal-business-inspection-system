package com.municipality.inspection.auth.exception;

public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException() {
        super("Bu e-posta adresi zaten kullanılıyor");
    }
}
