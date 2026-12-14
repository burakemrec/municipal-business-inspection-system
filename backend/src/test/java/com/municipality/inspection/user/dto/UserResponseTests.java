package com.municipality.inspection.user.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class UserResponseTests {

    @Test
    void shouldNotExposePasswordFields() {
        assertThat(Arrays.stream(UserResponse.class.getRecordComponents()))
                .extracting(component -> component.getName().toLowerCase())
                .noneMatch(name -> name.contains("password"));
    }
}
