package com.example.ERD_generator.auth.dto;

public record AuthRequest(
        String email,
        String password
) {
}
