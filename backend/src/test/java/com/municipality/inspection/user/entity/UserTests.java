package com.municipality.inspection.user.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UserTests {

    @Test
    void shouldNormalizeUserFieldsAndInitializeAuditTimestamps() {
        User user = new User(
                "  Ayşe ",
                " Yılmaz  ",
                "  AYSE.YILMAZ@EXAMPLE.COM ",
                "$2a$10$exampleHashForEntityTest",
                Role.OFFICER
        );

        user.onCreate();

        assertThat(user.getFirstName()).isEqualTo("Ayşe");
        assertThat(user.getLastName()).isEqualTo("Yılmaz");
        assertThat(user.getEmail()).isEqualTo("ayse.yilmaz@example.com");
        assertThat(user.isActive()).isTrue();
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void shouldRejectBlankRequiredFields() {
        assertThatIllegalArgumentException().isThrownBy(() -> new User(
                " ",
                "Yılmaz",
                "ayse@example.com",
                "$2a$10$exampleHashForEntityTest",
                Role.OFFICER
        ));
    }

    @Test
    void shouldUpdateAndNormalizeManagedFieldsWithoutChangingPassword() {
        User user = new User(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                "$2a$10$unchangedHash",
                Role.OFFICER
        );

        user.update(
                "  Ayşe Nur ",
                " Demir ",
                " NEW@EXAMPLE.COM ",
                Role.ADMIN,
                false
        );

        assertThat(user.getFirstName()).isEqualTo("Ayşe Nur");
        assertThat(user.getLastName()).isEqualTo("Demir");
        assertThat(user.getEmail()).isEqualTo("new@example.com");
        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        assertThat(user.isActive()).isFalse();
        assertThat(user.getPasswordHash()).isEqualTo("$2a$10$unchangedHash");
    }
}
