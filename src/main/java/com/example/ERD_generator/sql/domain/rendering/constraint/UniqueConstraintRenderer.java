package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.UniqueConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

public final class UniqueConstraintRenderer
        implements ConstraintRenderer<UniqueConstraint> {

    @Override
    public Class<UniqueConstraint> constraintType() {
        return UniqueConstraint.class;
    }

    @Override
    public String render(
            String tableName,
            UniqueConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        SqlIdentifierRenderer identifier =
                context.identifierRenderer();

        String constraintName =
                context.constraintNameGenerator()
                        .unique(
                                tableName,
                                constraint.columns(),
                                context.dialect()
                        );

        return "ALTER TABLE "
                + identifier.render(tableName)
                + " ADD CONSTRAINT "
                + identifier.render(constraintName)
                + " UNIQUE ("
                + identifier.renderAll(
                constraint.columns()
        )
                + ");";
    }
}
