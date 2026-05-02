package com.example.ERD_generator.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record AuthResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "Alice")
        String name,
        @Schema(example = "alice@example.com")
        String email,
        @Schema(example = "USER")
        String role
) {
}
