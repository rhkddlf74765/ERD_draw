package com.example.ERD_generator.diagram.domain.relational.view;

public record RelationalColumnItemView(
        Long schemaId,
        String name,
        String dataType,
        boolean primaryKey,
        boolean foreignKey,
        boolean nullable
) {
}
