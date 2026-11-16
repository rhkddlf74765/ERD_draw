package com.example.ERD_generator.sql.application.projection;

public record SqlPrimaryKeyRow(
        Long tableId,
        String columnName,
        int position
) {
}
