package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.CheckConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

public final class CheckConstraintRenderer
        implements ConstraintRenderer<CheckConstraint> {

    @Override
    public Class<CheckConstraint> constraintType() {
        return CheckConstraint.class;
    }

    @Override
    public String render(
            String tableName,
            CheckConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        SqlIdentifierRenderer identifier =
                context.identifierRenderer();

        String constraintName =
                context.constraintNameGenerator()
                        .check(
                                tableName,
                                occurrence,
                                context.dialect()
                        );

        return "ALTER TABLE "
                + identifier.render(tableName)
                + " ADD CONSTRAINT "
                + identifier.render(constraintName)
                + " CHECK ("
                + constraint.expression()
                + ");";
    }
}