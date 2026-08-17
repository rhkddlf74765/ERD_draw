package com.example.ERD_generator.sql.configuration;

import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.generation.SqlGenerationEngine;
import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.rendering.constraint.CheckConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.ConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.ConstraintRendererDispatcher;
import com.example.ERD_generator.sql.domain.rendering.constraint.ForeignKeyConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.PrimaryKeyConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.UniqueConstraintRenderer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class SqlGenerationConfiguration {

    /*
     * =========================================================
     * Common Naming
     * =========================================================
     */

    @Bean
    public ConstraintNameGenerator constraintNameGenerator() {
        return new ConstraintNameGenerator();
    }

    /*
     * =========================================================
     * Common Constraint Renderers
     * =========================================================
     */

    @Bean
    public PrimaryKeyConstraintRenderer primaryKeyConstraintRenderer() {
        return new PrimaryKeyConstraintRenderer();
    }

    @Bean
    public UniqueConstraintRenderer uniqueConstraintRenderer() {
        return new UniqueConstraintRenderer();
    }

    @Bean
    public ForeignKeyConstraintRenderer foreignKeyConstraintRenderer() {
        return new ForeignKeyConstraintRenderer();
    }

    @Bean
    public CheckConstraintRenderer checkConstraintRenderer() {
        return new CheckConstraintRenderer();
    }

    /*
     * =========================================================
     * Constraint Dispatcher
     * =========================================================
     */

    @Bean
    public ConstraintRendererDispatcher constraintRendererDispatcher(
            List<ConstraintRenderer<? extends TableConstraint>> renderers
    ) {
        return new ConstraintRendererDispatcher(
                renderers
        );
    }

    /*
     * =========================================================
     * Dialect Generator Resolver
     * =========================================================
     */

    @Bean
    public SqlDialectGeneratorResolver sqlDialectGeneratorResolver(
            List<SqlDialectGenerator> generators
    ) {
        return new SqlDialectGeneratorResolver(
                generators
        );
    }

    /*
     * =========================================================
     * Public Generation Engine
     * =========================================================
     */

    @Bean
    public SqlGenerationEngine sqlGenerationEngine(
            SqlDialectGeneratorResolver resolver
    ) {
        return new SqlGenerationEngine(
                resolver
        );
    }
}
