package com.municipality.inspection.auth.service;

import com.municipality.inspection.common.config.JwtProperties;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTests {

    private static final String SECRET =
            "test_secret_with_at_least_32_characters";
    private static final Instant NOW = Instant.parse("2026-07-27T10:00:00Z");

    @Test
    void shouldIssueSignedAccessTokenWithExpectedClaims() {
        SecretKey secretKey = new SecretKeySpec(
                SECRET.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );
        JwtService jwtService = new JwtService(
                NimbusJwtEncoder.withSecretKey(secretKey)
                        .algorithm(MacAlgorithm.HS256)
                        .build(),
                new JwtProperties(
                        SECRET,
                        "https://municipality-inspection.local",
                        15,
                        7
                ),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        User user = new User(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                "$2a$10$exampleHashForJwtTest",
                Role.OFFICER
        );

        JwtService.AccessToken accessToken = jwtService.issue(user);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(jwt -> OAuth2TokenValidatorResult.success());
        Jwt jwt = decoder.decode(accessToken.value());

        assertThat(jwt.getSubject()).isEqualTo("ayse@example.com");
        assertThat(jwt.getIssuer().toString())
                .isEqualTo("https://municipality-inspection.local");
        assertThat(jwt.getClaimAsStringList("roles"))
                .containsExactly("OFFICER");
        assertThat(accessToken.expiresAt()).isEqualTo(NOW.plusSeconds(900));
    }
}
