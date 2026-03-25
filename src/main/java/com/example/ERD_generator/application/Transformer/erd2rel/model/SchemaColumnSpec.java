package com.example.ERD_generator.application.Transformer.erd2rel.model;

import com.example.ERD_generator.relationalModel.domain.SchemaColumn;

public record SchemaColumnSpec(
        SchemaColumn column,
        String ownerTableName
) {
}
