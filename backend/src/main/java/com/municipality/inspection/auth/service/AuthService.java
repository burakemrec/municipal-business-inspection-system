package com.municipality.inspection.auth.service;

import com.municipality.inspection.auth.dto.LoginRequest;
import com.municipality.inspection.auth.dto.RegisterRequest;
import com.municipality.inspection.auth.dto.TokenResponse;
import com.municipality.inspection.auth.exception.DuplicateEmailException;
import com.municipality.inspection.auth.service.JwtService.AccessToken;
import com.municipality.inspection.auth.service.RefreshTokenService.IssuedRefreshToken;
import com.municipality.inspection.auth.service.RefreshTokenService.RotatedRefreshToken;
import com.municipality.inspection.user.dto.UserResponse;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

@Service
@Profile("!test")
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final Clock clock;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordService passwordService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            Clock clock) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.clock = clock;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateEmailException();
        }

        User user = new User(
                request.firstName(),
                request.lastName(),
                request.email(),
                passwordService.hash(request.password()),
                Role.CITIZEN
        );
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.email(),
                        request.password()
                )
        );
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Kullanıcı bulunamadı"));

        return issueTokenPair(user);
    }

    @Transactional
    public TokenResponse refresh(String rawRefreshToken) {
        RotatedRefreshToken rotated =
                refreshTokenService.rotate(rawRefreshToken);
        AccessToken accessToken = jwtService.issue(rotated.user());
        return toResponse(accessToken, rotated.refreshToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    private TokenResponse issueTokenPair(User user) {
        AccessToken accessToken = jwtService.issue(user);
        IssuedRefreshToken refreshToken = refreshTokenService.issue(user);
        return toResponse(accessToken, refreshToken);
    }

    private TokenResponse toResponse(
            AccessToken accessToken,
            IssuedRefreshToken refreshToken) {
        long expiresIn = Math.max(
                0,
                Duration.between(clock.instant(), accessToken.expiresAt()).toSeconds()
        );
        return new TokenResponse(
                accessToken.value(),
                refreshToken.value(),
                "Bearer",
                expiresIn
        );
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
