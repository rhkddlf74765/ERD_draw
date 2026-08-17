package com.example.ERD_generator.sql.domain.dialect.mysql;

import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

import java.util.List;
import java.util.Objects;

public final class MySqlGenerator
        implements SqlDialectGenerator {

    private final ConstraintNameGenerator constraintNameGenerator;

    public MySqlGenerator(
            ConstraintNameGenerator constraintNameGenerator
    ) {
        this.constraintNameGenerator =
                Objects.requireNonNull(constraintNameGenerator);
    }

    @Override
    public SqlDialect dialect() {
        return SqlDialect.MYSQL;
    }

    @Override
    public List<String> generate(
            SqlPreparationContext context
    ) {
        throw new UnsupportedOperationException("TODO");
    }
}
