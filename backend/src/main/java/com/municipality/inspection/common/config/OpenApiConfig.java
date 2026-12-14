package com.municipality.inspection.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    OpenAPI municipalityInspectionOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Zabıta İşletme Denetim API")
                        .description("""
                                Belediye işletme denetimleri için vatandaş,
                                zabıta ve yönetici uç noktaları.
                                Korumalı isteklerde login cevabındaki access
                                token Bearer JWT olarak gönderilir.
                                """)
                        .version("v1")
                        .contact(new Contact()
                                .name("Belediye Bilgi İşlem"))
                        .license(new License()
                                .name("Kurum içi kullanım")))
                .components(new Components().addSecuritySchemes(
                        BEARER_AUTH,
                        new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                ));
    }
}
