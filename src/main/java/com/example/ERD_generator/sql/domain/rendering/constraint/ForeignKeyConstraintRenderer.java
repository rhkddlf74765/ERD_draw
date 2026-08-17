package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.ForeignKeyConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

public final class ForeignKeyConstraintRenderer
        implements ConstraintRenderer<ForeignKeyConstraint> {

    @Override
    public Class<ForeignKeyConstraint> constraintType() {
        return ForeignKeyConstraint.class;
    }

    @Override
    public String render(
            String tableName,
            ForeignKeyConstraint constraint,
            int occurrence,
            DialectRenderingProfile context
    ) {
        SqlIdentifierRenderer identifier =
                context.identifierRenderer();

        ForeignKeyRenderingPolicy policy =
                context.foreignKeyRenderingPolicy();

        String constraintName =
                context.constraintNameGenerator()
                        .foreignKey(
                                tableName,
                                constraint.localColumns(),
                                constraint.referencedTable(),
                                context.dialect()
                        );

        return "ALTER TABLE "
                + identifier.render(tableName)
                + " ADD CONSTRAINT "
                + identifier.render(constraintName)
                + " FOREIGN KEY ("
                + identifier.renderAll(
                constraint.localColumns()
        )
                + ") REFERENCES "
                + identifier.render(
                constraint.referencedTable()
        )
                + " ("
                + identifier.renderAll(
                constraint.referencedColumns()
        )
                + ")"
                + policy.renderMatch(
                constraint.matchType()
        )
                + policy.renderOnDelete(
                constraint.onDelete()
        )
                + policy.renderOnUpdate(
                constraint.onUpdate()
        )
                + policy.renderDeferrable(
                constraint.deferrable()
        )
                + ";";
    }
}
