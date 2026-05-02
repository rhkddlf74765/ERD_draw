package com.example.ERD_generator.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record SignupRequest(
        @Schema(example = "Alice")
        String name,
        @Schema(example = "alice@example.com")
        String email,
        @Schema(example = "password1234")
        String password
) {
}
