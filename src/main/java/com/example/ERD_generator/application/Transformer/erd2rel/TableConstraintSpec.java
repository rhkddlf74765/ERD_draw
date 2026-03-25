package com.example.ERD_generator.application.Transformer.erd2rel;

import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;

public record TableConstraintSpec(
        String targetTableName,
        ConstraintType type,
        String constraintName,
        List<String> columnNames
) {
}
