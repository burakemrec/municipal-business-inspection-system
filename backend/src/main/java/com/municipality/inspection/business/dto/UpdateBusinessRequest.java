package com.municipality.inspection.business.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateBusinessRequest(
        @NotBlank(message = "İşletme adı boş bırakılamaz")
        @Size(max = 200, message = "İşletme adı en fazla 200 karakter olabilir")
        String name,

        @Size(max = 2000, message = "Açıklama en fazla 2000 karakter olabilir")
        String description,

        @NotNull(message = "Kategori zorunludur")
        Long categoryId,

        @NotBlank(message = "Adres boş bırakılamaz")
        @Size(max = 500, message = "Adres en fazla 500 karakter olabilir")
        String address,

        @NotBlank(message = "İlçe boş bırakılamaz")
        @Size(max = 100, message = "İlçe en fazla 100 karakter olabilir")
        String district,

        @NotBlank(message = "Şehir boş bırakılamaz")
        @Size(max = 100, message = "Şehir en fazla 100 karakter olabilir")
        String city,

        @DecimalMin(value = "-90", message = "Enlem -90 değerinden küçük olamaz")
        @DecimalMax(value = "90", message = "Enlem 90 değerinden büyük olamaz")
        @Digits(integer = 3, fraction = 6, message = "Enlem en fazla 6 ondalık basamak içerebilir")
        BigDecimal latitude,

        @DecimalMin(value = "-180", message = "Boylam -180 değerinden küçük olamaz")
        @DecimalMax(value = "180", message = "Boylam 180 değerinden büyük olamaz")
        @Digits(integer = 3, fraction = 6, message = "Boylam en fazla 6 ondalık basamak içerebilir")
        BigDecimal longitude,

        @Size(max = 30, message = "Telefon en fazla 30 karakter olabilir")
        String phone,

        @NotNull(message = "Aktiflik bilgisi zorunludur")
        Boolean active
) {
}
