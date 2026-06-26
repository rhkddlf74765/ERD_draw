package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import java.time.LocalDateTime;

public record WorkSpaceSummaryResponse(
        Long id,
        String name,
        boolean selected,
        SqlDialectType sqlDialect,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public WorkSpaceSummaryResponse {
        if (sqlDialect == null) {
            sqlDialect = SqlDialectType.MYSQL;
        }
    }
}
