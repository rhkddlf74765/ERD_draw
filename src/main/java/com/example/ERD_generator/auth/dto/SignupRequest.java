package com.example.ERD_generator.auth.dto;

public record SignupRequest(
        String name,
        String email,
        String password
) {
}
