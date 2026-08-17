package com.example.ERD_generator.sql.domain.dialect.postgres.rendering.type;

import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

public final class PostgreSqlTypeRenderer {

    public String render(
            SqlPreparationContext.ColumnType type
    ) {
        return switch (type.family()) {

            case INTEGER ->
                    "INTEGER";

            case BIGINT ->
                    "BIGINT";

            case VARCHAR ->
                    renderLengthType(
                            "VARCHAR",
                            type.length()
                    );

            case CHAR ->
                    renderLengthType(
                            "CHAR",
                            type.length()
                    );

            case TEXT ->
                    "TEXT";

            case BOOLEAN ->
                    "BOOLEAN";

            case DECIMAL ->
                    renderNumeric(
                            type.precision(),
                            type.scale()
                    );

            case FLOAT ->
                    "REAL";

            case DOUBLE ->
                    "DOUBLE PRECISION";

            case DATE ->
                    "DATE";

            case TIMESTAMP ->
                    "TIMESTAMP";

            case UUID ->
                    "UUID";
        };
    }

    private String renderLengthType(
            String typeName,
            Integer length
    ) {
        if (length == null) {
            return typeName;
        }

        return typeName
                + "("
                + length
                + ")";
    }

    private String renderNumeric(
            Integer precision,
            Integer scale
    ) {
        if (precision == null) {
            return "NUMERIC";
        }

        if (scale == null) {
            return "NUMERIC("
                    + precision
                    + ")";
        }

        return "NUMERIC("
                + precision
                + ", "
                + scale
                + ")";
    }
}
