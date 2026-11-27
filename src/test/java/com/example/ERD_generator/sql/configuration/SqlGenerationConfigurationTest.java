package com.example.ERD_generator.sql.configuration;

import com.example.ERD_generator.support.IntegrationTest;
import com.example.ERD_generator.sql.configuration.dialect.PostgreSqlGenerationConfiguration;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.dialect.postgres.PostgreSqlGenerator;
import com.example.ERD_generator.sql.domain.generation.SqlGenerationEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringJUnitConfig
@ContextConfiguration(
        classes = {
                SqlGenerationConfiguration.class,
                PostgreSqlGenerationConfiguration.class
        }
)
@IntegrationTest
@DisplayName("SQL 생성 스프링 설정")
class SqlGenerationConfigurationTest {

    @Autowired
    private SqlGenerationEngine sqlGenerationEngine;

    @Autowired
    private SqlDialectGeneratorResolver resolver;

    @Test
    @DisplayName("SQL Generation Engine이 정상적으로 조립된다")
    void configureSqlGenerationEngine() {
        assertNotNull(
                sqlGenerationEngine
        );
    }

    @Test
    @DisplayName("PostgreSQL Generator가 Resolver에 등록된다")
    void registerPostgreSqlGenerator() {
        var generator =
                resolver.resolve(
                        SqlDialect.POSTGRESQL
                );

        assertInstanceOf(
                PostgreSqlGenerator.class,
                generator
        );
    }

    @Test
    @DisplayName("실제 설정에서 고를 수 있는 방언은 생성기가 구현된 PostgreSQL뿐이다")
    void supportedDialectsAreOnlyImplementedOnes() {
        // when
        var dialects = resolver.supportedDialects();

        // then
        org.assertj.core.api.Assertions.assertThat(dialects).containsExactly(SqlDialect.POSTGRESQL);
    }
}
