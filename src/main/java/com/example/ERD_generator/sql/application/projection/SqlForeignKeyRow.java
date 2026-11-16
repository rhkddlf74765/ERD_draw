package com.example.ERD_generator.sql.application.projection;

public record SqlForeignKeyRow(
        Long tableId,
        Long groupId,
        String localColumnName,
        String referencedTableName,
        String referencedColumnName,
        int position
) {
}
