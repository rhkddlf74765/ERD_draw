package com.example.ERD_generator.diagram.domain.relational;

public record RelationalColumnItem(
        Long schemaId,
        String name,
        String dataType,
        boolean primaryKey,
        boolean foreignKey,
        boolean nullable
) {
}
