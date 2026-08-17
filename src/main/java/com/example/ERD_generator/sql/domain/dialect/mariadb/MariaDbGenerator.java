package com.example.ERD_generator.sql.domain.dialect.mariadb;

import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

import java.util.List;
import java.util.Objects;

public final class MariaDbGenerator
        implements SqlDialectGenerator {

    private final ConstraintNameGenerator constraintNameGenerator;

    public MariaDbGenerator(
            ConstraintNameGenerator constraintNameGenerator
    ) {
        this.constraintNameGenerator =
                Objects.requireNonNull(constraintNameGenerator);
    }

    @Override
    public SqlDialect dialect() {
        return SqlDialect.MARIADB;
    }

    @Override
    public List<String> generate(
            SqlPreparationContext context
    ) {
        throw new UnsupportedOperationException("TODO");
    }
}
