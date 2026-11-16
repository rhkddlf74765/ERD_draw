package com.example.ERD_generator.diagram.application.service.projection;

import com.example.ERD_generator.common.type.AttributeType;

public record RelationalDiagramColumnRow(
        Long tableId,
        Long columnId,
        String columnName,
        AttributeType dataType,
        boolean primaryKey,
        boolean foreignKey,
        boolean nullable
) {
}
