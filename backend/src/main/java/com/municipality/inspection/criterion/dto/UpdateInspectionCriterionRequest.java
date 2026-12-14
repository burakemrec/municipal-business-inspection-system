package com.municipality.inspection.criterion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateInspectionCriterionRequest(
        @NotBlank(message = "Kriter adı boş bırakılamaz")
        @Size(max = 200, message = "Kriter adı en fazla 200 karakter olabilir")
        String name,

        @Size(max = 2000, message = "Açıklama en fazla 2000 karakter olabilir")
        String description,

        Long categoryId,

        @NotNull(message = "Ağırlık zorunludur")
        @DecimalMin(value = "0.01", message = "Ağırlık en az 0.01 olmalıdır")
        @Digits(integer = 4, fraction = 2, message = "Ağırlık en fazla 4 tam ve 2 ondalık basamak içerebilir")
        BigDecimal weight,

        @NotNull(message = "Görüntüleme sırası zorunludur")
        @Min(value = 0, message = "Görüntüleme sırası negatif olamaz")
        Integer displayOrder,

        @NotNull(message = "Aktiflik bilgisi zorunludur")
        Boolean active
) {
}
