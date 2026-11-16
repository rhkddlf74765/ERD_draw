package com.example.ERD_generator.sql.application.projection;

public record SqlCompositeUniqueRow(
        Long tableId,
        Long groupId,
        String columnName,
        int position
) {
}
