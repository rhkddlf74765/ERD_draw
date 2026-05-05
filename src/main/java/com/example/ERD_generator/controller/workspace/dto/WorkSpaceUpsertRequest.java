package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import java.util.List;

public record WorkSpaceUpsertRequest(
        String name,
        SqlDialectType sqlDialect,
        List<WorkSpaceLinePayload> lines
) {
}
