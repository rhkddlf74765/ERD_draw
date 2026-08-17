package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.PrimaryKeyConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

public final class PrimaryKeyConstraintRenderer
        implements ConstraintRenderer<PrimaryKeyConstraint> {

    @Override
    public Class<PrimaryKeyConstraint> constraintType() {
        return PrimaryKeyConstraint.class;
    }

    @Override
    public String render(
            String tableName,
            PrimaryKeyConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        SqlIdentifierRenderer identifier =
                context.identifierRenderer();

        String constraintName =
                context.constraintNameGenerator()
                        .primaryKey(
                                tableName,
                                context.dialect()
                        );

        return "ALTER TABLE "
                + identifier.render(tableName)
                + " ADD CONSTRAINT "
                + identifier.render(constraintName)
                + " PRIMARY KEY ("
                + identifier.renderAll(
                constraint.columns()
        )
                + ");";
    }
}
