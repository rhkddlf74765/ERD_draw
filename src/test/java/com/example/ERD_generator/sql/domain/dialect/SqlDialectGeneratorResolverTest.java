package com.example.ERD_generator.sql.domain.dialect;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGenerator;
import com.example.ERD_generator.sql.domain.dialect.SqlDialectGeneratorResolver;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

@UnitTest
@DisplayName("SQL 방언별 생성기 선택")
class SqlDialectGeneratorResolverTest {

    @Test
    @DisplayName("POSTGRESQL Dialect에 대응하는 Generator를 반환한다")
    void resolvePostgreSqlGenerator() {
        // given
        SqlDialectGenerator postgreSqlGenerator =
                new StubSqlDialectGenerator(SqlDialect.POSTGRESQL);

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(postgreSqlGenerator)
                );

        // when
        SqlDialectGenerator result =
                resolver.resolve(SqlDialect.POSTGRESQL);

        // then
        assertSame(postgreSqlGenerator, result);
    }

    @Test
    @DisplayName("MYSQL Dialect에 대응하는 Generator를 반환한다")
    void resolveMySqlGenerator() {
        // given
        SqlDialectGenerator mySqlGenerator =
                new StubSqlDialectGenerator(SqlDialect.MYSQL);

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(mySqlGenerator)
                );

        // when
        SqlDialectGenerator result =
                resolver.resolve(SqlDialect.MYSQL);

        // then
        assertSame(mySqlGenerator, result);
    }

    @Test
    @DisplayName("MARIADB Dialect에 대응하는 Generator를 반환한다")
    void resolveMariaDbGenerator() {
        // given
        SqlDialectGenerator mariaDbGenerator =
                new StubSqlDialectGenerator(SqlDialect.MARIADB);

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(mariaDbGenerator)
                );

        // when
        SqlDialectGenerator result =
                resolver.resolve(SqlDialect.MARIADB);

        // then
        assertSame(mariaDbGenerator, result);
    }

    @Test
    @DisplayName("여러 Generator가 등록되어 있어도 요청한 Dialect의 Generator를 반환한다")
    void resolveGeneratorAmongMultipleGenerators() {
        // given
        SqlDialectGenerator postgreSqlGenerator =
                new StubSqlDialectGenerator(SqlDialect.POSTGRESQL);

        SqlDialectGenerator mySqlGenerator =
                new StubSqlDialectGenerator(SqlDialect.MYSQL);

        SqlDialectGenerator mariaDbGenerator =
                new StubSqlDialectGenerator(SqlDialect.MARIADB);

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(
                                postgreSqlGenerator,
                                mySqlGenerator,
                                mariaDbGenerator
                        )
                );

        // when
        SqlDialectGenerator result =
                resolver.resolve(SqlDialect.MYSQL);

        // then
        assertSame(mySqlGenerator, result);
    }

    @Test
    @DisplayName("요청한 Dialect에 대응하는 Generator가 등록되어 있지 않으면 예외가 발생한다")
    void rejectUnsupportedDialect() {
        // given
        SqlDialectGenerator postgreSqlGenerator =
                new StubSqlDialectGenerator(SqlDialect.POSTGRESQL);

        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(postgreSqlGenerator)
                );

        // when & then
        assertThrows(
                com.example.ERD_generator.exception.UnsupportedSqlDialectException.class,
                () -> resolver.resolve(SqlDialect.MYSQL)
        );
    }

    @Test
    @DisplayName("지원 방언 목록에는 생성기가 등록된 방언만 나온다")
    void supportedDialectsAreRegisteredOnes() {
        // given
        SqlDialectGeneratorResolver resolver =
                new SqlDialectGeneratorResolver(
                        List.of(new StubSqlDialectGenerator(SqlDialect.POSTGRESQL))
                );

        // when & then
        org.assertj.core.api.Assertions.assertThat(resolver.supportedDialects())
                .containsExactly(SqlDialect.POSTGRESQL);
        org.assertj.core.api.Assertions.assertThat(resolver.supports(SqlDialect.MYSQL)).isFalse();
    }

    private static final class StubSqlDialectGenerator
            implements SqlDialectGenerator {

        private final SqlDialect dialect;

        private StubSqlDialectGenerator(SqlDialect dialect) {
            this.dialect = dialect;
        }

        @Override
        public SqlDialect dialect() {
            return dialect;
        }

        @Override
        public List<String> generate(
                SqlPreparationContext context
        ) {
            return List.of();
        }
    }
}