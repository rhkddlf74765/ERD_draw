package com.example.ERD_generator.sql.domain.dialect.postgres;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.preparation.*;
import com.example.ERD_generator.sql.domain.preparation.constraint.ForeignKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.PrimaryKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.UniqueConstraint;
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

        appendConstraintsOfType(
                statements,
                context,
                PrimaryKeyConstraint.class
        );

        appendConstraintsOfType(
                statements,
                context,
                UniqueConstraint.class
        );

        appendNonReferentialConstraints(
                statements,
                context
        );

        appendConstraintsOfType(
                statements,
                context,
                ForeignKeyConstraint.class
        );

        return List.copyOf(statements);
    }

    private <C extends TableConstraint> void appendConstraintsOfType(
            List<String> statements,
            SqlPreparationContext context,
            Class<C> constraintType
    ) {
        for (SqlPreparationContext.Table table : context.tables()) {

            List<TableConstraint> constraints =
                    table.constraints()
                            .stream()
                            .filter(constraintType::isInstance)
                            .toList();

            appendRenderedConstraints(
                    statements,
                    table.name(),
                    constraints
            );
        }
    }

    private void appendNonReferentialConstraints(
            List<String> statements,
            SqlPreparationContext context
    ) {
        for (SqlPreparationContext.Table table : context.tables()) {

            List<TableConstraint> constraints =
                    table.constraints()
                            .stream()
                            .filter(this::isNonReferentialConstraint)
                            .toList();

            appendRenderedConstraints(
                    statements,
                    table.name(),
                    constraints
            );
        }
    }

    private boolean isNonReferentialConstraint(
            TableConstraint constraint
    ) {
        return !(constraint instanceof PrimaryKeyConstraint)
                && !(constraint instanceof UniqueConstraint)
                && !(constraint instanceof ForeignKeyConstraint);
    }

    private void appendRenderedConstraints(
            List<String> statements,
            String tableName,
            List<TableConstraint> constraints
    ) {
        if (constraints.isEmpty()) {
            return;
        }

        statements.addAll(
                constraintDispatcher.renderAll(
                        tableName,
                        constraints,
                        renderingContext
                )
        );
    }
}
