package com.municipality.inspection.auth.exception;

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Refresh token geçersiz veya süresi dolmuş");
    }
}
