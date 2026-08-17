package com.example.ERD_generator.sql.domain.rendering.constraint;

import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;

public interface ConstraintRenderer<C extends TableConstraint> {

    Class<C> constraintType();

    String render(
            String tableName,
            C constraint,
            int occurrence,
            DialectRenderingProfile context
    );
}
