package com.example.ERD_generator.auth.dto;

public record AuthPayload(
        String token,
        AuthResponse response
) {
}
