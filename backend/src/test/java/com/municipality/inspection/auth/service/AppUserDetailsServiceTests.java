package com.municipality.inspection.auth.service;

import com.municipality.inspection.user.entity.Role;
import com.municipality.inspection.user.entity.User;
import com.municipality.inspection.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppUserDetailsServiceTests {

    @Test
    void shouldLoadActiveUserWithRoleAuthority() {
        User user = new User(
                "Ayşe",
                "Yılmaz",
                "ayse@example.com",
                "$2a$10$exampleHashForSecurityTest",
                Role.OFFICER
        );
        AppUserDetailsService userDetailsService =
                new AppUserDetailsService(repositoryReturning(email -> Optional.of(user)));

        UserDetails userDetails =
                userDetailsService.loadUserByUsername("AYSE@EXAMPLE.COM");

        assertThat(userDetails.getUsername()).isEqualTo("ayse@example.com");
        assertThat(userDetails.getPassword()).isEqualTo(user.getPasswordHash());
        assertThat(userDetails.isEnabled()).isTrue();
        assertThat(userDetails.getAuthorities())
                .extracting(authority -> authority.getAuthority())
                .containsExactly("ROLE_OFFICER");
    }

    @Test
    void shouldRejectUnknownUser() {
        AppUserDetailsService userDetailsService =
                new AppUserDetailsService(repositoryReturning(email -> Optional.empty()));

        assertThatThrownBy(() ->
                userDetailsService.loadUserByUsername("unknown@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Kullanıcı bulunamadı");
    }

    private UserRepository repositoryReturning(
            Function<String, Optional<User>> findByEmail) {
        return (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("findByEmailIgnoreCase")) {
                        return findByEmail.apply((String) arguments[0]);
                    }
                    if (method.getName().equals("toString")) {
                        return "UserRepositoryTestDouble";
                    }
                    throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
