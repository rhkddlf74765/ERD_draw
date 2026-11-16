package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;

public record WorkspaceUpdateRequest(
        String name,
        SqlDialect sqlDialect
) {
    public boolean isNameBlank() {
        return name == null || name.isBlank();
    }
}
