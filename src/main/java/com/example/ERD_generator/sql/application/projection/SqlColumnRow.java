package com.example.ERD_generator.sql.application.projection;

import com.example.ERD_generator.common.type.AttributeType;

public record SqlColumnRow(
        Long tableId,
        Long columnId,
        String columnName,
        AttributeType columnType
) {
}
