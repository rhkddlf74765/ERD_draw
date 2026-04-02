package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.TableConstraintFragment;
import com.example.ERD_generator.common.type.ConstraintType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class FragmentUnitTest {

    private SqlDialect dialect;

    @BeforeEach
    void setUp() {
        this.dialect = new MysqlDialect();
    }

    @Nested
    @DisplayName("ColumnFragment 단위 테스트")
    class ColumnFragmentTest {
        @Test
        @DisplayName("기본 타입과 NOT NULL, PK 제약 조건이 올바르게 생성되어야 한다")
        void columnWithBasicConstraints() {
            ColumnFragment frag = new ColumnFragment("user_id", "BIGINT");
            frag.addConstraint(ConstraintType.NOT_NULL);
            frag.addConstraint(ConstraintType.PRIMARY_KEY);

            assertThat(frag.toSql(dialect)).isEqualTo("`user_id` BIGINT NOT NULL PRIMARY KEY");
        }

        @Test
        @DisplayName("제약 조건을 제거하면 SQL 생성 결과에서 제외되어야 한다")
        void removeConstraintTest() {
            ColumnFragment frag = new ColumnFragment("email", "VARCHAR");
            frag.addConstraint(ConstraintType.UNIQUE_KEY);

            // 제거 수행
            frag.removeConstraint(ConstraintType.UNIQUE_KEY);

            assertThat(frag.toSql(dialect)).doesNotContain("UNIQUE");
        }
    }

    @Nested
    @DisplayName("TableConstraintFragment 단위 테스트")
    class TableConstraintFragmentTest {
        @Test
        @DisplayName("복합 컬럼을 가진 UNIQUE 제약 구문이 올바르게 생성되어야 한다")
        void compositeUniqueTest() {
            TableConstraintFragment frag = new TableConstraintFragment(
                    ConstraintType.UNIQUE_KEY,
                    List.of("col_a", "col_b")
            );

            assertThat(frag.toSql(dialect)).isEqualTo("UNIQUE (`col_a`, `col_b`)");
        }
    }

    @Nested
    @DisplayName("FkFragment 단위 테스트")
    class FkFragmentTest {
        @Test
        @DisplayName("외래키 설정을 위한 ALTER TABLE 구문이 정확한 형식으로 생성되어야 한다")
        void foreignKeyAlterTest() {
            FkFragment frag = new FkFragment("orders", "user_id", "users", "id");

            String sql = frag.toSql(dialect);
            assertThat(sql).contains("ALTER TABLE `orders` ADD CONSTRAINT `fk_orders_user_id`")
                    .contains("FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);");
        }
    }

    @Nested
    @DisplayName("SqlScript 통합 조립 테스트")
    class SqlScriptAssemblyTest {
        @Test
        @DisplayName("모든 파편이 조립되어 유효한 CREATE TABLE 문을 형성해야 한다")
        void fullAssemblyTest() {
            SqlScript script = new SqlScript("products");

            // 컬럼 추가
            ColumnFragment col = new ColumnFragment("price", "INT");
            col.addConstraint(ConstraintType.NOT_NULL);
            script.addColumnFragment("price", col);

            // 테이블 제약 추가
            TableConstraintFragment pk = new TableConstraintFragment(ConstraintType.PRIMARY_KEY, List.of("id"));
            script.addTableFragment(pk);

            String result = script.assemble(dialect);

            assertThat(result).contains("CREATE TABLE `products` (")
                    .contains("`price` INT NOT NULL")
                    .contains("PRIMARY KEY (`id`)")
                    .contains(");");
        }
    }
}