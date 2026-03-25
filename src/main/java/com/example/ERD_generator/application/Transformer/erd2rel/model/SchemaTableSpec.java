package com.example.ERD_generator.application.Transformer.erd2rel.model;

public record SchemaTableSpec(

        String tableName,
        TableOrigin origin
) {
    public enum TableOrigin {
        GENERAL,
        JUNCTION
    }
}
