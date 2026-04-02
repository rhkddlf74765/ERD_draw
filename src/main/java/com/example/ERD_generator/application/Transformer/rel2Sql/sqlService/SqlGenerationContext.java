package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;

public record SqlGenerationContext(
        SchemaTable table,
        SqlDialect dialect
) {
}
