package com.municipality.inspection.auth.service;

import com.municipality.inspection.auth.entity.RefreshToken;
import com.municipality.inspection.auth.exception.InvalidRefreshTokenException;
import com.municipality.inspection.auth.repository.RefreshTokenRepository;
import com.municipality.inspection.common.config.JwtProperties;
import com.municipality.inspection.user.entity.User;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
@Profile("!test")
public class RefreshTokenService {

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository repository;
    private final JwtProperties properties;
    private final SecureRandom secureRandom;
    private final Clock clock;

    public RefreshTokenService(
            RefreshTokenRepository repository,
            JwtProperties properties,
            SecureRandom secureRandom,
            Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.secureRandom = secureRandom;
        this.clock = clock;
    }

    @Transactional
    public IssuedRefreshToken issue(User user) {
        return createAndSave(user);
    }

    @Transactional
    public RotatedRefreshToken rotate(String rawToken) {
        RefreshToken current = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = clock.instant();

        if (!current.isUsableAt(now) || !current.getUser().isActive()) {
            current.revoke(now);
            throw new InvalidRefreshTokenException();
        }

        current.revoke(now);
        IssuedRefreshToken replacement = createAndSave(current.getUser());
        return new RotatedRefreshToken(current.getUser(), replacement);
    }

    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> token.revoke(clock.instant()));
    }

    private IssuedRefreshToken createAndSave(User user) {
        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
        Instant expiresAt = clock.instant().plus(
                properties.refreshTokenDays(),
                ChronoUnit.DAYS
        );

        repository.save(new RefreshToken(user, hash(rawToken), expiresAt));
        return new IssuedRefreshToken(rawToken, expiresAt);
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(rawToken.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 kullanılamıyor", exception);
        }
    }

    public record IssuedRefreshToken(String value, Instant expiresAt) {
    }

    public record RotatedRefreshToken(
            User user,
            IssuedRefreshToken refreshToken) {
    }
}
