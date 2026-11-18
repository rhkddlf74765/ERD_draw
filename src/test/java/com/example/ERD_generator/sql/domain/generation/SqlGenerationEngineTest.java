package com.example.ERD_generator.sql.domain.generation;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
import com.example.ERD_generator.sql.domain.generation.SqlGenerationEngine;
import com.example.ERD_generator.sql.domain.preparation.GenerationStrategy;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.sql.domain.preparation.TypeFamily;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

@UnitTest
@DisplayName("SQL 생성 엔진")
class SqlGenerationEngineTest {

    @Test
    @DisplayName("SqlPreparationContext와 Dialect를 전달하여 SQL 생성을 실행할 수 있다")
    void execute() {
        // given
        SqlPreparationContext context = emptyContext();

        SqlDialectGenerator generator =
                new StubSqlDialectGenerator(
                        SqlDialect.POSTGRESQL,
                        List.of("CREATE TABLE users (...);")
                );

        SqlGenerationEngine engine =
                engine(generator);

        // when
        SqlGeneratedContent result =
                engine.execute(
                        context,
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                List.of("CREATE TABLE users (...);"),
                result.statements()
        );
    }

    @Test
    @DisplayName("지정된 Dialect에 대응되는 Generator를 사용한다")
    void executeWithSelectedDialect() {
        // given
        SqlDialectGenerator postgreSqlGenerator =
                new StubSqlDialectGenerator(
                        SqlDialect.POSTGRESQL,
                        List.of("POSTGRESQL SQL")
                );

        SqlDialectGenerator mySqlGenerator =
                new StubSqlDialectGenerator(
                        SqlDialect.MYSQL,
                        List.of("MYSQL SQL")
                );

        SqlGenerationEngine engine =
                engine(
                        postgreSqlGenerator,
                        mySqlGenerator
                );

        // when
        SqlGeneratedContent result =
                engine.execute(
                        emptyContext(),
                        SqlDialect.MYSQL
                );

        // then
        assertEquals(
                List.of("MYSQL SQL"),
                result.statements()
        );
    }

    @Test
    @DisplayName("execute는 SqlGeneratedContent를 반환한다")
    void returnGeneratedContent() {
        // given
        SqlGenerationEngine engine =
                engine(
                        new StubSqlDialectGenerator(
                                SqlDialect.POSTGRESQL,
                                List.of()
                        )
                );

        // when
        SqlGeneratedContent result =
                engine.execute(
                        emptyContext(),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                SqlDialect.POSTGRESQL,
                result.sqlDialect()
        );

        assertEquals(
                List.of(),
                result.statements()
        );
    }

    @Test
    @DisplayName("생성 결과에는 사용된 Dialect가 포함된다")
    void generatedContentContainsDialect() {
        // given
        SqlGenerationEngine engine =
                engine(
                        new StubSqlDialectGenerator(
                                SqlDialect.MARIADB,
                                List.of()
                        )
                );

        // when
        SqlGeneratedContent result =
                engine.execute(
                        emptyContext(),
                        SqlDialect.MARIADB
                );

        // then
        assertEquals(
                SqlDialect.MARIADB,
                result.sqlDialect()
        );
    }

    @Test
    @DisplayName("생성 결과에는 Generator가 생성한 SQL statement들이 포함된다")
    void generatedContentContainsStatements() {
        // given
        List<String> generated =
                List.of(
                        "CREATE TABLE users (...);",
                        "CREATE TABLE orders (...);"
                );

        SqlGenerationEngine engine =
                engine(
                        new StubSqlDialectGenerator(
                                SqlDialect.POSTGRESQL,
                                generated
                        )
                );

        // when
        SqlGeneratedContent result =
                engine.execute(
                        emptyContext(),
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                generated,
                result.statements()
        );
    }

    @Test
    @DisplayName("여러 테이블을 가진 Context를 실행할 수 있다")
    void executeMultipleTables() {
        // given
        SqlPreparationContext context =
                new SqlPreparationContext(
                        List.of(
                                table("users"),
                                table("workspace")
                        )
                );

        List<String> generatedStatements =
                List.of(
                        "statement-1",
                        "statement-2"
                );

        SqlDialectGenerator generator =
                new SqlDialectGenerator() {

                    @Override
                    public SqlDialect dialect() {
                        return SqlDialect.POSTGRESQL;
                    }

                    @Override
                    public List<String> generate(
                            SqlPreparationContext receivedContext
                    ) {
                        assertSame(
                                context,
                                receivedContext
                        );

                        assertEquals(
                                2,
                                receivedContext.tables().size()
                        );

                        return generatedStatements;
                    }
                };

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(generator)
                );

        SqlGenerationEngine engine =
                new SqlGenerationEngine(
                        resolver
                );

        // when
        SqlGeneratedContent result =
                engine.execute(
                        context,
                        SqlDialect.POSTGRESQL
                );

        // then
        assertEquals(
                SqlDialect.POSTGRESQL,
                result.sqlDialect()
        );

        assertEquals(
                generatedStatements,
                result.statements()
        );
    }

    @Test
    @DisplayName("하나의 Engine으로 서로 다른 SQL 생성을 독립적으로 수행할 수 있다")
    void executeIndependently() {
        // given
        SqlDialectGenerator postgreSqlGenerator =
                new StubSqlDialectGenerator(
                        SqlDialect.POSTGRESQL,
                        List.of("POSTGRESQL SQL")
                );

        SqlDialectGenerator mySqlGenerator =
                new StubSqlDialectGenerator(
                        SqlDialect.MYSQL,
                        List.of("MYSQL SQL")
                );

        SqlGenerationEngine engine =
                engine(
                        postgreSqlGenerator,
                        mySqlGenerator
                );

        // when
        SqlGeneratedContent first =
                engine.execute(
                        emptyContext(),
                        SqlDialect.POSTGRESQL
                );

        SqlGeneratedContent second =
                engine.execute(
                        emptyContext(),
                        SqlDialect.MYSQL
                );

        // then
        assertEquals(
                SqlDialect.POSTGRESQL,
                first.sqlDialect()
        );
        assertEquals(
                List.of("POSTGRESQL SQL"),
                first.statements()
        );

        assertEquals(
                SqlDialect.MYSQL,
                second.sqlDialect()
        );
        assertEquals(
                List.of("MYSQL SQL"),
                second.statements()
        );
    }


    /*
     * =========================================================
     * Fixture
     * =========================================================
     */

    private SqlGenerationEngine engine(
            SqlDialectGenerator... generators
    ) {
        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(generators)
                );

        return new SqlGenerationEngine(resolver);
    }

    private SqlPreparationContext emptyContext() {
        return new SqlPreparationContext(
                List.of()
        );
    }

    private SqlPreparationContext.Table emptyTable(
            String name
    ) {
        return new SqlPreparationContext.Table(
                name,
                List.of(),
                List.of()
        );
    }

    private static final class StubSqlDialectGenerator
            implements SqlDialectGenerator {

        private final SqlDialect dialect;
        private final List<String> result;

        private StubSqlDialectGenerator(
                SqlDialect dialect,
                List<String> result
        ) {
            this.dialect = dialect;
            this.result = result;
        }

        @Override
        public SqlDialect dialect() {
            return dialect;
        }

        @Override
        public List<String> generate(
                SqlPreparationContext context
        ) {
            return result;
        }
    }

    private SqlPreparationContext.Table table(
            String name
    ) {
        return new SqlPreparationContext.Table(
                name,
                List.of(
                        new SqlPreparationContext.Column(
                                "id",
                                new SqlPreparationContext.ColumnType(
                                        TypeFamily.BIGINT,
                                        null,
                                        null,
                                        null
                                ),
                                false,
                                null,
                                GenerationStrategy.NONE
                        )
                ),
                List.of()
        );
    }
}