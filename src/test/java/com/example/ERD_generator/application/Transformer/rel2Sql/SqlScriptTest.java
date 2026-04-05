package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;
import com.example.ERD_generator.common.type.ConstraintType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;

public class SqlScriptTest {

    @Test
    @DisplayName("컬럼 정의와 테이블 제약을 조립해 CREATE TABLE 문을 만든다")
    void toSql_createTableOnly() {
        SqlScript script = new SqlScript("`member`");

        script.addColumnDefinition("`id` BIGINT NOT NULL");
        script.addColumnDefinition("`email` VARCHAR(255) UNIQUE");
        script.addTableConstraint("CONSTRAINT `PK_member` PRIMARY KEY (`id`)");

        String sql = script.toSql();

        assertThat(sql)
                .contains("CREATE TABLE `member` (")
                .contains("`id` BIGINT NOT NULL")
                .contains("`email` VARCHAR(255) UNIQUE")
                .contains("CONSTRAINT `PK_member` PRIMARY KEY (`id`)")
                .endsWith(");");
    }

    @Test
    @DisplayName("ALTER TABLE 구문이 있으면 CREATE TABLE 뒤에 이어 붙는다")
    void toSql_withPostStatements() {
        SqlScript script = new SqlScript("`project`");

        script.addColumnDefinition("`id` BIGINT");
        script.addColumnDefinition("`team_id` BIGINT");
        script.addTableConstraint("CONSTRAINT `PK_project` PRIMARY KEY (`id`)");
        script.addPostStatement(
                "ALTER TABLE `project` ADD CONSTRAINT `FK_project_team` FOREIGN KEY (`team_id`) REFERENCES `team` (`id`);"
        );

        String sql = script.toSql();

        assertThat(sql)
                .contains("CREATE TABLE `project` (")
                .contains("CONSTRAINT `PK_project` PRIMARY KEY (`id`)")
                .contains("ALTER TABLE `project` ADD CONSTRAINT `FK_project_team`")
                .contains("REFERENCES `team` (`id`);");
    }

    @Test
    @DisplayName("빈 문자열이나 공백 문자열은 추가되지 않는다")
    void ignoreBlankFragments() {
        SqlScript script = new SqlScript("`sample`");

        script.addColumnDefinition("`id` BIGINT");
        script.addColumnDefinition("  ");
        script.addTableConstraint("");
        script.addPostStatement(null);

        String sql = script.toSql();

        assertThat(sql)
                .contains("`id` BIGINT")
                .doesNotContain("null");
    }
}
