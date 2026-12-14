package com.municipality.inspection.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token boş bırakılamaz")
        @Size(max = 512, message = "Refresh token geçersiz")
        String refreshToken
) {
}
