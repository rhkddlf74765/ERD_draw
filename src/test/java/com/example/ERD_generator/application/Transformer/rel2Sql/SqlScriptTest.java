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

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class SqlScriptTest {

    private SqlDialect mysqlDialect;

    @BeforeEach
    void setUp() {
        // 테스트에 사용할 Dialect 주입 (MySQL 기준)
        this.mysqlDialect = new MysqlDialect();
    }

    @Nested
    @DisplayName("ColumnFragment 테스트")
    class ColumnFragmentTest {

        @Test
        @DisplayName("컬럼명, 타입 및 기본 제약조건(NOT NULL, PK)이 SQL로 잘 변환되는지 확인한다")
        void toSql_WithBasicConstraints() {
            // given
            ColumnFragment col = new ColumnFragment("user_id", "BIGINT");
            col.addConstraint(ConstraintType.NOT_NULL);
            col.addConstraint(ConstraintType.PRIMARY_KEY);

            // when
            String sql = col.toSql(mysqlDialect);

            // then
            assertThat(sql).isEqualTo("`user_id` BIGINT NOT NULL PRIMARY KEY");
        }

        @Test
        @DisplayName("제약조건 제거(removeConstraint) 시 SQL 결과에서 해당 키워드가 사라져야 한다")
        void toSql_AfterRemovingConstraint() {
            // given
            ColumnFragment col = new ColumnFragment("email", "VARCHAR");
            col.addConstraint(ConstraintType.UNIQUE_KEY);

            // when: 복합 제약으로 이동하기 위해 단일 제약 제거
            col.removeConstraint(ConstraintType.UNIQUE_KEY);
            String sql = col.toSql(mysqlDialect);

            // then
            assertThat(sql).doesNotContain("UNIQUE");
            assertThat(sql).contains("`email` VARCHAR(255)");
        }
    }

    @Nested
    @DisplayName("TableConstraintFragment 테스트")
    class TableConstraintTest {

        @Test
        @DisplayName("여러 컬럼이 묶인 복합 UNIQUE 제약 구문을 생성한다")
        void toSql_CompositeUnique() {
            // given
            TableConstraintFragment frag = new TableConstraintFragment(
                    ConstraintType.UNIQUE_KEY,
                    List.of("col_a", "col_b")
            );

            // when
            String sql = frag.toSql(mysqlDialect);

            // then
            assertThat(sql).isEqualTo("UNIQUE (`col_a`, `col_b`)");
        }
    }

    @Nested
    @DisplayName("FkFragment 테스트")
    class FkFragmentTest {

        @Test
        @DisplayName("외래키 생성을 위한 ALTER TABLE 구문을 생성한다")
        void toSql_ForeignKey() {
            // given
            FkFragment frag = new FkFragment("orders", "user_id", "users", "id");

            // when
            String sql = frag.toSql(mysqlDialect);

            // then
            assertThat(sql).contains("ALTER TABLE `orders` ADD CONSTRAINT `fk_orders_user_id`")
                    .contains("FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);");
        }
    }

    @Nested
    @DisplayName("SqlScript 통합 조립 테스트")
    class AssembleTest {

        @Test
        @DisplayName("모든 파편이 추가되었을 때 최종적인 CREATE TABLE 문이 조립되어야 한다")
        void assemble_FullSql() {
            // given
            SqlScript script = new SqlScript("member");

            // 1. 컬럼 파편 추가
            ColumnFragment c1 = new ColumnFragment("id", "BIGINT");
            c1.addConstraint(ConstraintType.NOT_NULL);
            script.addColumnFragment("id", c1);

            // 2. 테이블 제약 파편 추가
            TableConstraintFragment pk = new TableConstraintFragment(
                    ConstraintType.PRIMARY_KEY,
                    List.of("id")
            );
            script.addTableFragment(pk);

            // 3. 외래키 파편 추가
            FkFragment fk = new FkFragment("member", "team_id", "team", "id");
            script.addFkFragment(fk);

            // when
            String finalSql = script.assemble(mysqlDialect);

            // then
            assertThat(finalSql)
                    .contains("CREATE TABLE `member` (")
                    .contains("`id` BIGINT NOT NULL")
                    .contains("PRIMARY KEY (`id`)")
                    .contains("ALTER TABLE `member` ADD CONSTRAINT `fk_member_team_id`")
                    .contains("REFERENCES `team` (`id`);");
        }
    }
}
