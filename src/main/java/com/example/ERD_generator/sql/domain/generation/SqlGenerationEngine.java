package com.example.ERD_generator.sql.domain.generation;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

import java.util.List;
import java.util.Objects;

public final class SqlGenerationEngine {

    private final SqlDialectGeneratorResolver generatorResolver;

    public SqlGenerationEngine(
            SqlDialectGeneratorResolver generatorResolver
    ) {
        this.generatorResolver =
                Objects.requireNonNull(generatorResolver);
    }

    public SqlGeneratedContent execute(
            SqlPreparationContext context,
            SqlDialect dialect
    ) {
        Objects.requireNonNull(context);
        Objects.requireNonNull(dialect);

        SqlDialectGenerator generator =
                generatorResolver.resolve(dialect);

        List<String> statements =  generator.generate(context);

        return new SqlGeneratedContent(
                dialect,
                statements
        );
    }

}
