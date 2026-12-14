package com.municipality.inspection.user.service;

import com.municipality.inspection.auth.exception.DuplicateEmailException;
import com.municipality.inspection.auth.service.PasswordService;
import com.municipality.inspection.common.dto.PageResponse;
import com.municipality.inspection.user.dto.CreateUserRequest;
import com.municipality.inspection.user.dto.UpdateUserRequest;
import com.municipality.inspection.user.dto.UserResponse;
import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.exception.InvalidUserSortException;
import com.municipality.inspection.user.exception.SelfAdminProtectionException;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminUserServiceTests {

    @Test
    void shouldCreateOfficerWithHashedPassword() {
        AdminUserService service = service((method, arguments) ->
                switch (method.getName()) {
                    case "existsByEmailIgnoreCase" -> false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                });

        UserResponse response = service.create(new CreateUserRequest(
                "Ayşe",
                "Yılmaz",
                "AYSE@EXAMPLE.COM",
                "StrongPassword123!",
                Role.OFFICER
        ));

        assertThat(response.email()).isEqualTo("ayse@example.com");
        assertThat(response.role()).isEqualTo(Role.OFFICER);
    }

    @Test
    void shouldRejectDuplicateEmailOnCreate() {
        AdminUserService service = service((method, arguments) ->
                method.getName().equals("existsByEmailIgnoreCase")
                        ? true
                        : unsupported(method));

        assertThatThrownBy(() -> service.create(new CreateUserRequest(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                "StrongPassword123!",
                Role.OFFICER
        ))).isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void shouldSearchWithSafeSortingAndFilters() {
        User user = user(10L, "citizen@example.com", Role.CITIZEN);
        AdminUserService service = service((method, arguments) -> {
            assertThat(method.getName()).isEqualTo("search");
            assertThat(arguments[0]).isEqualTo("citizen");
            assertThat(arguments[1]).isEqualTo(Role.CITIZEN);
            assertThat(arguments[2]).isEqualTo(true);
            Pageable pageable = (Pageable) arguments[3];
            assertThat(pageable.getPageNumber()).isEqualTo(1);
            assertThat(pageable.getPageSize()).isEqualTo(5);
            assertThat(pageable.getSort().getOrderFor("email")
                    .getDirection()).isEqualTo(Sort.Direction.ASC);
            return new PageImpl<>(List.of(user), pageable, 6);
        });

        PageResponse<UserResponse> response = service.search(
                " citizen ",
                Role.CITIZEN,
                true,
                1,
                5,
                "email",
                Sort.Direction.ASC
        );

        assertThat(response.totalElements()).isEqualTo(6);
        assertThat(response.content()).singleElement()
                .extracting(UserResponse::email)
                .isEqualTo("citizen@example.com");
    }

    @Test
    void shouldRejectUnsafeSortField() {
        AdminUserService service = service((method, arguments) ->
                unsupported(method));

        assertThatThrownBy(() -> service.search(
                null,
                null,
                null,
                0,
                20,
                "passwordHash",
                Sort.Direction.ASC
        )).isInstanceOf(InvalidUserSortException.class);
    }

    @Test
    void shouldUpdateAnotherUserWithoutChangingPasswordHash() {
        User officer = user(10L, "officer@example.com", Role.OFFICER);
        String oldHash = officer.getPasswordHash();
        AdminUserService service = service((method, arguments) ->
                switch (method.getName()) {
                    case "findById" -> Optional.of(officer);
                    case "existsByEmailIgnoreCaseAndIdNot" -> false;
                    case "saveAndFlush" -> arguments[0];
                    default -> unsupported(method);
                });

        UserResponse response = service.update(
                10L,
                new UpdateUserRequest(
                        "Ayşe",
                        "Demir",
                        "new@example.com",
                        Role.CITIZEN,
                        false
                ),
                "admin@example.com"
        );

        assertThat(response.email()).isEqualTo("new@example.com");
        assertThat(response.role()).isEqualTo(Role.CITIZEN);
        assertThat(response.active()).isFalse();
        assertThat(officer.getPasswordHash()).isEqualTo(oldHash);
    }

    @Test
    void shouldProtectCurrentAdminSecurityFields() {
        User admin = user(1L, "admin@example.com", Role.ADMIN);
        AdminUserService service = service((method, arguments) ->
                method.getName().equals("findById")
                        ? Optional.of(admin)
                        : unsupported(method));

        assertThatThrownBy(() -> service.update(
                1L,
                new UpdateUserRequest(
                        "Admin",
                        "User",
                        "admin@example.com",
                        Role.ADMIN,
                        false
                ),
                "admin@example.com"
        )).isInstanceOf(SelfAdminProtectionException.class);
    }

    private AdminUserService service(RepositoryAnswer answer) {
        UserRepository repository = UserRepository.class.cast(
                Proxy.newProxyInstance(
                        UserRepository.class.getClassLoader(),
                        new Class<?>[]{UserRepository.class},
                        (proxy, method, arguments) -> {
                            if (method.getName().equals("toString")) {
                                return "UserRepositoryTestDouble";
                            }
                            return answer.answer(method, arguments);
                        }
                )
        );
        return new AdminUserService(
                repository,
                new PasswordService(new TestPasswordEncoder())
        );
    }

    private User user(Long id, String email, Role role) {
        User user = new User(
                "Test",
                "User",
                email,
                "hashed:ExistingPassword",
                role
        );
        setField(user, "id", id);
        return user;
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private static Object unsupported(Method method) {
        throw new UnsupportedOperationException(method.getName());
    }

    @FunctionalInterface
    private interface RepositoryAnswer {
        Object answer(Method method, Object[] arguments);
    }

    private static class TestPasswordEncoder implements PasswordEncoder {

        @Override
        public String encode(CharSequence rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(
                CharSequence rawPassword,
                String encodedPassword) {
            return encodedPassword.equals(encode(rawPassword));
        }
    }
}
