package com.municipality.inspection.auth.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordServiceTests {

    private final PasswordService passwordService =
            new PasswordService(new BCryptPasswordEncoder(4));

    @Test
    void shouldHashAndMatchPassword() {
        String rawPassword = "StrongPassword123!";

        String passwordHash = passwordService.hash(rawPassword);

        assertThat(passwordHash).isNotEqualTo(rawPassword);
        assertThat(passwordHash).startsWith("$2");
        assertThat(passwordService.matches(rawPassword, passwordHash)).isTrue();
        assertThat(passwordService.matches("WrongPassword123!", passwordHash)).isFalse();
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {
        String rawPassword = "StrongPassword123!";

        assertThat(passwordService.hash(rawPassword))
                .isNotEqualTo(passwordService.hash(rawPassword));
    }
}
