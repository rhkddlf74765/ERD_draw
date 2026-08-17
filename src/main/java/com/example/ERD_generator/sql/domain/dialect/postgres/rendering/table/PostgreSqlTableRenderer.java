package com.example.ERD_generator.sql.domain.dialect.postgres.rendering.table;

import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.column.PostgreSqlColumnRenderer;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.table.TableRenderer;

import java.util.Objects;
import java.util.stream.Collectors;

public final class PostgreSqlTableRenderer
        implements TableRenderer {

    private final PostgreSqlColumnRenderer columnRenderer;

    public PostgreSqlTableRenderer(
            PostgreSqlColumnRenderer columnRenderer
    ) {
        this.columnRenderer =
                Objects.requireNonNull(columnRenderer);
    }

    @Override
    public String render(
            SqlPreparationContext.Table table,
            DialectRenderingProfile context
    ) {
        String columns =
                table.columns().stream()
                        .map(
                                column ->
                                        columnRenderer.render(
                                                column,
                                                context
                                        )
                        )
                        .collect(
                                Collectors.joining(
                                        ",\n    "
                                )
                        );

        return "CREATE TABLE "
                + context.identifierRenderer().render(table.name())
                + " (\n    "
                + columns
                + "\n);";
    }
}
