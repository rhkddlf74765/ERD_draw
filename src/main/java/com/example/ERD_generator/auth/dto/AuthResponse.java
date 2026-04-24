package com.example.ERD_generator.auth.dto;

public record AuthResponse(
        Long id,
        String name,
        String email,
        String role,
        Long selectedWorkspaceId
) {
}
