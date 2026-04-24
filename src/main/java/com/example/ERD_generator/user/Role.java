package com.example.ERD_generator.user;

public enum Role {
    ADMIN,
    USER,
    MANAGER;

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
