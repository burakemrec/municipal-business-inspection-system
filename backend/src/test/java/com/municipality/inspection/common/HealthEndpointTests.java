package com.municipality.inspection.common;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.actuate.endpoint.HealthDescriptor;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest
class HealthEndpointTests {

    @Autowired
    private HealthEndpoint healthEndpoint;

    @Test
    void shouldReportApplicationAsUp() {
        HealthDescriptor health = healthEndpoint.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }
}
