package com.municipality.inspection.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTests {

    @Test
    void shouldDescribeApiAndJwtBearerSecurity() {
        OpenAPI openAPI = new OpenApiConfig()
                .municipalityInspectionOpenApi();

        assertThat(openAPI.getInfo().getTitle())
                .isEqualTo("Zabıta İşletme Denetim API");
        assertThat(openAPI.getInfo().getVersion()).isEqualTo("v1");

        SecurityScheme bearer = openAPI.getComponents()
                .getSecuritySchemes()
                .get(OpenApiConfig.BEARER_AUTH);
        assertThat(bearer.getType())
                .isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(bearer.getScheme()).isEqualTo("bearer");
        assertThat(bearer.getBearerFormat()).isEqualTo("JWT");
    }
}
