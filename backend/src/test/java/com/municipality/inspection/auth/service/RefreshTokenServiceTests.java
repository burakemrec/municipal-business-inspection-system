package com.municipality.inspection.auth.service;

import com.municipality.inspection.auth.entity.RefreshToken;
import com.municipality.inspection.auth.exception.InvalidRefreshTokenException;
import com.municipality.inspection.auth.repository.RefreshTokenRepository;
import com.municipality.inspection.common.config.JwtProperties;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefreshTokenServiceTests {

    private static final Instant NOW = Instant.parse("2026-07-27T10:00:00Z");

    @Test
    void shouldStoreOnlyHashAndRotateToken() {
        List<RefreshToken> storedTokens = new ArrayList<>();
        RefreshTokenService service = new RefreshTokenService(
                repositoryBackedBy(storedTokens),
                new JwtProperties(
                        "test_secret_with_at_least_32_characters",
                        "https://municipality-inspection.local",
                        15,
                        7
                ),
                new SequenceSecureRandom(),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        User user = new User(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                "$2a$10$exampleHashForRefreshServiceTest",
                Role.CITIZEN
        );

        RefreshTokenService.IssuedRefreshToken first = service.issue(user);
        RefreshTokenService.RotatedRefreshToken rotated =
                service.rotate(first.value());

        assertThat(storedTokens).hasSize(2);
        assertThat(storedTokens.getFirst().getTokenHash())
                .hasSize(64)
                .isNotEqualTo(first.value());
        assertThat(storedTokens.getFirst().getRevokedAt()).isEqualTo(NOW);
        assertThat(rotated.refreshToken().value()).isNotEqualTo(first.value());
        assertThat(rotated.user()).isSameAs(user);

        assertThatThrownBy(() -> service.rotate(first.value()))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    private RefreshTokenRepository repositoryBackedBy(
            List<RefreshToken> storedTokens) {
        return (RefreshTokenRepository) Proxy.newProxyInstance(
                RefreshTokenRepository.class.getClassLoader(),
                new Class<?>[]{RefreshTokenRepository.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "save" -> {
                        RefreshToken token = (RefreshToken) arguments[0];
                        storedTokens.add(token);
                        yield token;
                    }
                    case "findByTokenHash" -> storedTokens.stream()
                            .filter(token -> token.getTokenHash().equals(arguments[0]))
                            .findFirst();
                    case "toString" -> "RefreshTokenRepositoryTestDouble";
                    default -> throw new UnsupportedOperationException(
                            method.getName());
                }
        );
    }

    private static class SequenceSecureRandom extends SecureRandom {

        private byte nextValue = 1;

        @Override
        public void nextBytes(byte[] bytes) {
            Arrays.fill(bytes, nextValue++);
        }
    }
}
