package com.example.ERD_generator.sql.domain.dialect.postgres.rendering.identifier;

import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

public final class PostgreSqlIdentifierRenderer
        implements SqlIdentifierRenderer {

    @Override
    public String render(
            String identifier
    ) {
        return "\""
                + identifier.replace(
                "\"",
                "\"\""
        )
                + "\"";
    }
}