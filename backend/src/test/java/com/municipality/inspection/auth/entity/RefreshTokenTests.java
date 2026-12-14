package com.municipality.inspection.auth.entity;

import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenTests {

    @Test
    void shouldBecomeUnusableWhenRevokedOrExpired() {
        Instant now = Instant.parse("2026-07-27T10:00:00Z");
        RefreshToken refreshToken = new RefreshToken(
                new User(
                        "Ayşe",
                        "Yılmaz",
                        "ayse@example.com",
                        "$2a$10$exampleHashForRefreshTest",
                        Role.CITIZEN
                ),
                "a".repeat(64),
                now.plusSeconds(60)
        );

        assertThat(refreshToken.isUsableAt(now)).isTrue();
        assertThat(refreshToken.isUsableAt(now.plusSeconds(61))).isFalse();

        refreshToken.revoke(now.plusSeconds(1));

        assertThat(refreshToken.isUsableAt(now.plusSeconds(2))).isFalse();
        assertThat(refreshToken.getRevokedAt()).isEqualTo(now.plusSeconds(1));
    }
}
