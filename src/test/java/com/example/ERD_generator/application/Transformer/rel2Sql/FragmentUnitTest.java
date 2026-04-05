package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.*;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FragmentUnitTest {

    @Nested
    @DisplayName("MySQL Dialect 테스트")
    class MysqlDialectTest {

        private final SqlDialect dialect = new MysqlDialect();

        @Test
        @DisplayName("식별자는 백틱으로 감싸야 한다")
        void quoteIdentifier() {
            assertThat(dialect.quoteIdentifier("user")).isEqualTo("`user`");
        }

        @Test
        @DisplayName("AttributeType은 MySQL 타입으로 변환되어야 한다")
        void mapType() {
            assertThat(dialect.mapType(AttributeType.INT)).isEqualTo("INT");
            assertThat(dialect.mapType(AttributeType.VARCHAR)).isEqualTo("VARCHAR(255)");
            assertThat(dialect.mapType(AttributeType.BOOLEAN)).isEqualTo("BOOLEAN");
        }

        @Test
        @DisplayName("DEFAULT 문자열은 MySQL 문법에 맞게 포맷되어야 한다")
        void formatDefaultValue() {
            assertThat(dialect.formatDefaultValue("VARCHAR(255)", "ACTIVE")).isEqualTo("'ACTIVE'");
            assertThat(dialect.formatDefaultValue("BOOLEAN", "false")).isEqualTo("false");
            assertThat(dialect.formatDefaultValue("TIMESTAMP", "CURRENT_TIMESTAMP")).isEqualTo("CURRENT_TIMESTAMP");
            assertThat(dialect.formatDefaultValue("INT", "10")).isEqualTo("10");
        }
    }

    @Nested
    @DisplayName("PostgreSQL Dialect 테스트")
    class PostgresDialectTest {

        private final SqlDialect dialect = new PostgresDialect();

        @Test
        @DisplayName("식별자는 큰따옴표로 감싸야 한다")
        void quoteIdentifier() {
            assertThat(dialect.quoteIdentifier("user")).isEqualTo("\"user\"");
        }

        @Test
        @DisplayName("AttributeType은 PostgreSQL 타입으로 변환되어야 한다")
        void mapType() {
            assertThat(dialect.mapType(AttributeType.INT)).isEqualTo("INTEGER");
            assertThat(dialect.mapType(AttributeType.VARCHAR)).isEqualTo("VARCHAR");
            assertThat(dialect.mapType(AttributeType.DOUBLE)).isEqualTo("DOUBLE PRECISION");
        }

        @Test
        @DisplayName("DEFAULT 문자열은 PostgreSQL 문법에 맞게 포맷되어야 한다")
        void formatDefaultValue() {
            assertThat(dialect.formatDefaultValue("VARCHAR", "READY")).isEqualTo("'READY'");
            assertThat(dialect.formatDefaultValue("BOOLEAN", "true")).isEqualTo("true");
            assertThat(dialect.formatDefaultValue("TIMESTAMP", "NOW()")).isEqualTo("CURRENT_TIMESTAMP");
        }
    }

    @Nested
    @DisplayName("SqlDialectFactory 테스트")
    class SqlDialectFactoryTest {

        private final SqlDialectFactory factory = new SqlDialectFactory();

        @Test
        @DisplayName("MYSQL 요청 시 MysqlDialect를 반환해야 한다")
        void mysqlDialect() {
            assertThat(factory.get(SqlDialectType.MYSQL)).isInstanceOf(MysqlDialect.class);
        }

        @Test
        @DisplayName("POSTGRESQL 요청 시 PostgresDialect를 반환해야 한다")
        void postgresDialect() {
            assertThat(factory.get(SqlDialectType.POSTGRESQL)).isInstanceOf(PostgresDialect.class);
        }

        @Test
        @DisplayName("ORACLE은 아직 지원하지 않는다")
        void oracleDialect() {
            assertThatThrownBy(() -> factory.get(SqlDialectType.ORACLE))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}