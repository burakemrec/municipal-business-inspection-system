package com.municipality.inspection.common.bootstrap;

import com.municipality.inspection.auth.service.PasswordService;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DevelopmentUserBootstrapTests {

    @Test
    void shouldDoNothingWhenBootstrapIsDisabled() {
        RepositoryRecorder recorder = new RepositoryRecorder(Set.of());

        bootstrap(recorder, false, "admin@example.com", "StrongAdmin123!",
                "officer@example.com", "StrongOfficer123!").run(arguments());

        assertThat(recorder.savedUsers).isEmpty();
    }

    @Test
    void shouldCreateMissingAdminAndOfficerWithHashedPasswords() {
        RepositoryRecorder recorder = new RepositoryRecorder(Set.of());

        bootstrap(recorder, true, "admin@example.com", "StrongAdmin123!",
                "officer@example.com", "StrongOfficer123!").run(arguments());

        assertThat(recorder.savedUsers).hasSize(2);
        assertThat(recorder.savedUsers)
                .extracting(User::getRole)
                .containsExactly(Role.ADMIN, Role.OFFICER);
        assertThat(recorder.savedUsers)
                .extracting(User::getPasswordHash)
                .containsExactly(
                        "hashed:StrongAdmin123!",
                        "hashed:StrongOfficer123!");
    }

    @Test
    void shouldNotOverwriteExistingUsers() {
        RepositoryRecorder recorder = new RepositoryRecorder(
                Set.of("admin@example.com", "officer@example.com"));

        bootstrap(recorder, true, "admin@example.com", "StrongAdmin123!",
                "officer@example.com", "StrongOfficer123!").run(arguments());

        assertThat(recorder.savedUsers).isEmpty();
    }

    @Test
    void shouldRejectIncompleteCredentialsWithoutExposingPassword() {
        RepositoryRecorder recorder = new RepositoryRecorder(Set.of());

        assertThatThrownBy(() -> bootstrap(recorder, true, "admin@example.com", "short",
                "officer@example.com", "StrongOfficer123!").run(arguments()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DEV_ADMIN_PASSWORD")
                .satisfies(error -> assertThat(error.getMessage()).doesNotContain("short"));
    }

    private DevelopmentUserBootstrap bootstrap(
            RepositoryRecorder recorder,
            boolean enabled,
            String adminEmail,
            String adminPassword,
            String officerEmail,
            String officerPassword) {
        return new DevelopmentUserBootstrap(
                recorder.repository(),
                new PasswordService(new PrefixPasswordEncoder()),
                enabled,
                adminEmail,
                adminPassword,
                officerEmail,
                officerPassword);
    }

    private DefaultApplicationArguments arguments() {
        return new DefaultApplicationArguments(new String[0]);
    }

    private static final class RepositoryRecorder {

        private final Set<String> existingEmails;
        private final List<User> savedUsers = new ArrayList<>();

        private RepositoryRecorder(Set<String> existingEmails) {
            this.existingEmails = existingEmails;
        }

        private UserRepository repository() {
            return (UserRepository) Proxy.newProxyInstance(
                    UserRepository.class.getClassLoader(),
                    new Class<?>[]{UserRepository.class},
                    (proxy, method, arguments) -> switch (method.getName()) {
                        case "existsByEmailIgnoreCase" ->
                                existingEmails.contains((String) arguments[0]);
                        case "save" -> {
                            User user = (User) arguments[0];
                            savedUsers.add(user);
                            yield user;
                        }
                        case "toString" -> "DevelopmentUserBootstrapTestRepository";
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static final class PrefixPasswordEncoder implements PasswordEncoder {

        @Override
        public String encode(CharSequence rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(CharSequence rawPassword, String encodedPassword) {
            return encodedPassword.equals(encode(rawPassword));
        }
    }
}
