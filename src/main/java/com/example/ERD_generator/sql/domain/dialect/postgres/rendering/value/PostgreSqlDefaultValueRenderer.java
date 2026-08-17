package com.example.ERD_generator.sql.domain.dialect.postgres.rendering.value;

import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

public final class PostgreSqlDefaultValueRenderer {

    public String render(
            SqlPreparationContext.DefaultValue defaultValue
    ) {
        return switch (defaultValue.type()) {

            case STRING ->
                    renderString(
                            defaultValue.value()
                    );

            case NUMBER ->
                    defaultValue.value();

            case BOOLEAN ->
                    defaultValue.value()
                            .toUpperCase();

            case NULL ->
                    "NULL";

            case CURRENT_DATE ->
                    "CURRENT_DATE";

            case CURRENT_TIMESTAMP ->
                    "CURRENT_TIMESTAMP";
        };
    }

    private String renderString(
            String value
    ) {
        return "'"
                + value.replace(
                "'",
                "''"
        )
                + "'";
    }
}
