package com.municipality.inspection.inspection.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class InspectionResponseTests {

    @Test
    void shouldNotExposeOfficerPasswordOrEntityObjects() {
        Set<String> components = Arrays
                .stream(InspectionResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());

        assertThat(components)
                .doesNotContain(
                        "password",
                        "passwordHash",
                        "business",
                        "officer"
                )
                .contains(
                        "businessId",
                        "businessName",
                        "officerId",
                        "officerEmail",
                        "version"
                );
    }
}
