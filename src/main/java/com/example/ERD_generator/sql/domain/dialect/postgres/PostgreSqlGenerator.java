package com.example.ERD_generator.sql.domain.dialect.postgres;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.preparation.*;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.constraint.ConstraintRendererDispatcher;
import com.example.ERD_generator.sql.domain.rendering.table.TableRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PostgreSqlGenerator
        implements SqlDialectGenerator {

    private final TableRenderer tableRenderer;

    private final ConstraintRendererDispatcher constraintDispatcher;

    private final DialectRenderingProfile renderingContext;

    public PostgreSqlGenerator(
            TableRenderer tableRenderer,
            ConstraintRendererDispatcher constraintDispatcher,
            DialectRenderingProfile renderingContext
    ) {
        this.tableRenderer =
                Objects.requireNonNull(tableRenderer);

        this.constraintDispatcher =
                Objects.requireNonNull(
                        constraintDispatcher
                );

        this.renderingContext =
                Objects.requireNonNull(
                        renderingContext
                );
    }

    @Override
    public SqlDialect dialect() {
        return SqlDialect.POSTGRESQL;
    }

    @Override
    public List<String> generate(
            SqlPreparationContext context
    ) {
        List<String> statements =
                new ArrayList<>();

        /*
         * Phase 1
         *
         * 모든 Table을 먼저 생성한다.
         */
        for (SqlPreparationContext.Table table : context.tables()) {

            statements.add(
                    tableRenderer.render(
                            table,
                            renderingContext
                    )
            );
        }

        /*
         * Phase 2
         *
         * 모든 Table이 생성된 후
         * Constraint를 ALTER TABLE로 생성한다.
         */
        for (SqlPreparationContext.Table table : context.tables()) {

            statements.addAll(
                    constraintDispatcher.renderAll(
                            table.name(),
                            table.constraints(),
                            renderingContext
                    )
            );
        }

        return List.copyOf(statements);
    }
}