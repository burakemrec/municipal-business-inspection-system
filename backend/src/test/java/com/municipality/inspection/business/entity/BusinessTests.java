package com.municipality.inspection.business.entity;

import com.municipality.inspection.category.entity.BusinessCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessTests {

    @Test
    void shouldNormalizeFieldsAndStartActive() {
        Business business = business();

        assertThat(business.getName()).isEqualTo("Mavi Kafe");
        assertThat(business.getDescription()).isNull();
        assertThat(business.getAddress()).isEqualTo("Atatürk Caddesi 10");
        assertThat(business.getDistrict()).isEqualTo("Kadıköy");
        assertThat(business.getCity()).isEqualTo("İstanbul");
        assertThat(business.getPhone()).isEqualTo("0212 000 00 00");
        assertThat(business.isActive()).isTrue();
    }

    @Test
    void shouldDeactivateWithoutDeleting() {
        Business business = business();

        business.deactivate();

        assertThat(business.isActive()).isFalse();
    }

    private Business business() {
        return new Business(
                "  Mavi Kafe  ",
                " ",
                new BusinessCategory("Kafe", null),
                "  Atatürk Caddesi 10 ",
                " Kadıköy ",
                " İstanbul ",
                new BigDecimal("40.990000"),
                new BigDecimal("29.030000"),
                " 0212 000 00 00 "
        );
    }
}
