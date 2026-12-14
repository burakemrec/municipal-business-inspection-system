package com.municipality.inspection.common.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void shouldAllowHealthEndpointWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldAllowPublicBusinessEndpointWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/public/businesses"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAllowPublicInspectionEndpointWithoutAuthentication()
            throws Exception {
        mockMvc.perform(get("/api/public/businesses/1/inspections/latest"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldExposeOpenApiDescriptionWithoutAuthentication()
            throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title")
                        .value("Zabıta İşletme Denetim API"))
                .andExpect(jsonPath(
                        "$.components.securitySchemes.bearerAuth.scheme"
                ).value("bearer"));
    }

    @Test
    void shouldAllowErrorDispatchWithoutAuthenticationMaskingResponse() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void shouldRequireAuthenticationForOtherEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowAuthenticatedRequestThroughSecurityFilter() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectCitizenFromAdminCategoryEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/categories")
                        .with(user("citizen@example.com").roles("CITIZEN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminThroughCategorySecurityRule() throws Exception {
        mockMvc.perform(get("/api/admin/categories")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAllowOnlyAdminThroughDashboardSecurityRule()
            throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/dashboard")
                        .with(user("officer@example.com").roles("OFFICER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminThroughCriterionSecurityRule() throws Exception {
        mockMvc.perform(get("/api/admin/criteria")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectOfficerFromAdminCriterionEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/criteria")
                        .with(user("officer@example.com").roles("OFFICER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowOfficerThroughBusinessSecurityRule() throws Exception {
        mockMvc.perform(get("/api/businesses")
                        .with(user("officer@example.com").roles("OFFICER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldAllowAdminThroughBusinessSecurityRule() throws Exception {
        mockMvc.perform(get("/api/businesses")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectCitizenFromBusinessEndpoint() throws Exception {
        mockMvc.perform(get("/api/businesses")
                        .with(user("citizen@example.com").roles("CITIZEN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowOfficerThroughInspectionSecurityRule() throws Exception {
        mockMvc.perform(get("/api/officer/inspections/1")
                        .with(user("officer@example.com").roles("OFFICER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectAdminFromOfficerInspectionEndpoint() throws Exception {
        mockMvc.perform(get("/api/officer/inspections/1")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldProtectAvailableCriteriaAsOfficerEndpoint() throws Exception {
        mockMvc.perform(get("/api/officer/inspections/criteria")
                        .param("businessId", "1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/officer/inspections/criteria")
                        .param("businessId", "1")
                        .with(user("officer@example.com").roles("OFFICER")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/officer/inspections/criteria")
                        .param("businessId", "1")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAuthenticateValidSignedJwt() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://municipality-inspection.local")
                .subject("admin@example.com")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("roles", List.of("ADMIN"))
                .build();
        String accessToken = jwtEncoder
                .encode(JwtEncoderParameters.from(claims))
                .getTokenValue();

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldProvideBcryptPasswordEncoder() {
        String passwordHash = passwordEncoder.encode("StrongPassword123!");

        assertThat(passwordHash).startsWith("$2");
        assertThat(passwordEncoder.matches("StrongPassword123!", passwordHash)).isTrue();
    }
}
