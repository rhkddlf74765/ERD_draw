package com.example.ERD_generator.sql.domain.rendering;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.rendering.constraint.ForeignKeyRenderingPolicy;
import com.example.ERD_generator.sql.domain.rendering.identifier.SqlIdentifierRenderer;

import java.util.Objects;

public record DialectRenderingProfile(
        SqlDialect dialect,
        SqlIdentifierRenderer identifierRenderer,
        ConstraintNameGenerator constraintNameGenerator,
        ForeignKeyRenderingPolicy foreignKeyRenderingPolicy
) {

    public DialectRenderingProfile {
        Objects.requireNonNull(dialect);
        Objects.requireNonNull(identifierRenderer);
        Objects.requireNonNull(constraintNameGenerator);
        Objects.requireNonNull(foreignKeyRenderingPolicy);
    }
}
