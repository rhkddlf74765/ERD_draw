package com.example.ERD_generator.sql.configuration.dialect;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.postgres.PostgreSqlGenerator;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.column.PostgreSqlColumnRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.constraint.PostgreSqlForeignKeyRenderingPolicy;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.identifier.PostgreSqlIdentifierRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.table.PostgreSqlTableRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.type.PostgreSqlTypeRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.value.PostgreSqlDefaultValueRenderer;
import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.constraint.ConstraintRendererDispatcher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PostgreSqlGenerationConfiguration {

    public static final String POSTGRESQL_RENDERING_PROFILE =
            "postgreSqlRenderingProfile";

    /*
     * =========================================================
     * PostgreSQL Identifier
     * =========================================================
     */

    @Bean
    public PostgreSqlIdentifierRenderer postgreSqlIdentifierRenderer() {
        return new PostgreSqlIdentifierRenderer();
    }

    /*
     * =========================================================
     * PostgreSQL Constraint Policies
     * =========================================================
     */

    @Bean
    public PostgreSqlForeignKeyRenderingPolicy
    postgreSqlForeignKeyRenderingPolicy() {

        return new PostgreSqlForeignKeyRenderingPolicy();
    }

    /*
     * =========================================================
     * PostgreSQL Rendering Profile
     * =========================================================
     */

    @Bean(POSTGRESQL_RENDERING_PROFILE)
    public DialectRenderingProfile postgreSqlRenderingProfile(
            PostgreSqlIdentifierRenderer identifierRenderer,
            ConstraintNameGenerator constraintNameGenerator,
            PostgreSqlForeignKeyRenderingPolicy foreignKeyRenderingPolicy
    ) {
        return new DialectRenderingProfile(
                SqlDialect.POSTGRESQL,
                identifierRenderer,
                constraintNameGenerator,
                foreignKeyRenderingPolicy
        );
    }

    /*
     * =========================================================
     * PostgreSQL Type
     * =========================================================
     */

    @Bean
    public PostgreSqlTypeRenderer postgreSqlTypeRenderer() {
        return new PostgreSqlTypeRenderer();
    }

    /*
     * =========================================================
     * PostgreSQL Default Value
     * =========================================================
     */

    @Bean
    public PostgreSqlDefaultValueRenderer
    postgreSqlDefaultValueRenderer() {

        return new PostgreSqlDefaultValueRenderer();
    }

    /*
     * =========================================================
     * PostgreSQL Column
     * =========================================================
     */

    @Bean
    public PostgreSqlColumnRenderer postgreSqlColumnRenderer(
            PostgreSqlTypeRenderer typeRenderer,
            PostgreSqlDefaultValueRenderer defaultValueRenderer
    ) {
        return new PostgreSqlColumnRenderer(
                typeRenderer,
                defaultValueRenderer
        );
    }

    /*
     * =========================================================
     * PostgreSQL Table
     * =========================================================
     */

    @Bean
    public PostgreSqlTableRenderer postgreSqlTableRenderer(
            PostgreSqlColumnRenderer columnRenderer
    ) {
        return new PostgreSqlTableRenderer(
                columnRenderer
        );
    }

    /*
     * =========================================================
     * PostgreSQL Generator
     * =========================================================
     */

    @Bean
    public PostgreSqlGenerator postgreSqlGenerator(
            PostgreSqlTableRenderer tableRenderer,
            ConstraintRendererDispatcher constraintDispatcher,

            @Qualifier(POSTGRESQL_RENDERING_PROFILE)
            DialectRenderingProfile renderingProfile
    ) {
        return new PostgreSqlGenerator(
                tableRenderer,
                constraintDispatcher,
                renderingProfile
        );
    }
}
