package com.municipality.inspection.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateBusinessCategoryRequest(
        @NotBlank(message = "Kategori adı boş bırakılamaz")
        @Size(max = 150, message = "Kategori adı en fazla 150 karakter olabilir")
        String name,

        @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir")
        String description,

        @NotNull(message = "Aktiflik bilgisi zorunludur")
        Boolean active
) {
}
