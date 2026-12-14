package com.municipality.inspection.common.bootstrap;

import com.municipality.inspection.auth.service.PasswordService;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
@Profile("dev")
@Order(0)
public class DevelopmentUserBootstrap implements ApplicationRunner {

    private static final int MINIMUM_PASSWORD_LENGTH = 12;
    private static final int MAXIMUM_BCRYPT_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final boolean enabled;
    private final String adminEmail;
    private final String adminPassword;
    private final String officerEmail;
    private final String officerPassword;

    public DevelopmentUserBootstrap(
            UserRepository userRepository,
            PasswordService passwordService,
            @Value("${app.bootstrap.enabled:false}") boolean enabled,
            @Value("${app.bootstrap.admin-email:}") String adminEmail,
            @Value("${app.bootstrap.admin-password:}") String adminPassword,
            @Value("${app.bootstrap.officer-email:}") String officerEmail,
            @Value("${app.bootstrap.officer-password:}") String officerPassword) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.enabled = enabled;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.officerEmail = officerEmail;
        this.officerPassword = officerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (!enabled) {
            return;
        }

        validateCredentials("DEV_ADMIN", adminEmail, adminPassword);
        validateCredentials("DEV_OFFICER", officerEmail, officerPassword);
        createIfMissing("Yerel", "Yönetici", adminEmail, adminPassword, Role.ADMIN);
        createIfMissing("Yerel", "Zabıta", officerEmail, officerPassword, Role.OFFICER);
    }

    private void createIfMissing(
            String firstName,
            String lastName,
            String email,
            String rawPassword,
            Role role) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        userRepository.save(new User(
                firstName,
                lastName,
                email,
                passwordService.hash(rawPassword),
                role));
    }

    private void validateCredentials(String prefix, String email, String password) {
        if (email == null || email.isBlank()) {
            throw new IllegalStateException(prefix + "_EMAIL must be set when bootstrap is enabled");
        }
        if (password == null || password.length() < MINIMUM_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    prefix + "_PASSWORD must contain at least "
                            + MINIMUM_PASSWORD_LENGTH + " characters");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAXIMUM_BCRYPT_BYTES) {
            throw new IllegalStateException(
                    prefix + "_PASSWORD must not exceed "
                            + MAXIMUM_BCRYPT_BYTES + " UTF-8 bytes");
        }
    }
}
