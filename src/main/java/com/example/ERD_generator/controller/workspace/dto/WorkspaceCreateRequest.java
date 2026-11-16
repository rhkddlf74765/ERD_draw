package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;

public record WorkspaceCreateRequest(
        String name,
        SqlDialect sqlDialect
) {
}
