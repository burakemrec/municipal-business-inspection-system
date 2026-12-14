package com.municipality.inspection.user.exception;

public class SelfAdminProtectionException extends RuntimeException {

    public SelfAdminProtectionException() {
        super("Yönetici kendi e-postasını, aktifliğini veya ADMIN rolünü değiştiremez");
    }
}
