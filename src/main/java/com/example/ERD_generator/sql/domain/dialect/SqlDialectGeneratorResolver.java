package com.example.ERD_generator.sql.domain.dialect;

import java.util.*;

public final class SqlDialectGeneratorResolver {

    private final Map<SqlDialect, SqlDialectGenerator> generators;

    public SqlDialectGeneratorResolver(List<SqlDialectGenerator> generators) {
        Objects.requireNonNull(generators);

        this.generators = new EnumMap<>(SqlDialect.class);

        for (SqlDialectGenerator generator : generators) {

            this.generators.put(
                    generator.dialect(),
                    generator
            );
        }
    }

    public SqlDialectGenerator resolve(SqlDialect dialect) {
        SqlDialectGenerator generator = generators.get(dialect);

        if (generator == null) {
            throw new IllegalArgumentException(dialect + " is not supported");
        }

        return generator;
    }

}
