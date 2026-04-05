package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerator;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.ConstraintColumn;
import com.example.ERD_generator.relationalModel.domain.column.ForeignKeyColumnGroup;
import com.example.ERD_generator.relationalModel.domain.column.PrimaryKeyGroup;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


public class RtoSTransformerTest {

    private RtoSTransformer transformer;
    private MysqlDialect dialect;
    private SchemaTable memberTable;
    private SchemaTable teamTable;
    private SchemaTable projectTable;

    @BeforeEach
    void setUp() {
        transformer = new RtoSTransformer(new SqlGenerator());
        dialect = new MysqlDialect();

        teamTable = new SchemaTable("team", 1L);
        SchemaColumn teamId = createColumn("id", AttributeType.BIGINT, ConstraintType.NOT_NULL);
        SchemaColumn teamName = createColumn("name", AttributeType.VARCHAR, ConstraintType.NOT_NULL);
        SchemaColumn teamStatus = createColumnWithDefault("status", AttributeType.VARCHAR, "ACTIVE");
        SchemaColumn teamCode = createColumn("code", AttributeType.VARCHAR, ConstraintType.UNIQUE_KEY);
        SchemaColumn teamCreatedAt = createColumn("created_at", AttributeType.TIMESTAMP, ConstraintType.NOT_NULL);

        teamTable.addColumn(teamId);
        teamTable.addColumn(teamName);
        teamTable.addColumn(teamStatus);
        teamTable.addColumn(teamCode);
        teamTable.addColumn(teamCreatedAt);

        PrimaryKeyGroup teamPk = new PrimaryKeyGroup("PK_team");
        teamTable.setPrimaryKeyGroup(teamPk);
        teamPk.addColumn(teamId);

        memberTable = new SchemaTable("member", 1L);
        SchemaColumn memberId = createColumn("id", AttributeType.BIGINT);
        SchemaColumn memberGroupId = createColumn("group_id", AttributeType.BIGINT);
        SchemaColumn memberEmail = createColumn("email", AttributeType.VARCHAR, ConstraintType.UNIQUE_KEY, ConstraintType.NOT_NULL);
        SchemaColumn memberRole = createColumnWithDefault("role", AttributeType.VARCHAR, "USER");
        SchemaColumn memberAge = createColumn("age", AttributeType.INT, ConstraintType.NOT_NULL);

        memberTable.addColumn(memberId);
        memberTable.addColumn(memberGroupId);
        memberTable.addColumn(memberEmail);
        memberTable.addColumn(memberRole);
        memberTable.addColumn(memberAge);

        PrimaryKeyGroup memberPk = new PrimaryKeyGroup("PK_member");
        memberTable.setPrimaryKeyGroup(memberPk);
        memberPk.addColumn(memberId);
        memberPk.addColumn(memberGroupId);

        projectTable = new SchemaTable("project", 1L);
        SchemaColumn projectId = createColumn("id", AttributeType.BIGINT);
        SchemaColumn projectTitle = createColumn("title", AttributeType.VARCHAR, ConstraintType.NOT_NULL);
        SchemaColumn projectPublic = createColumnWithDefault("is_public", AttributeType.BOOLEAN, "false");
        SchemaColumn projectTeamId = createColumn("team_id", AttributeType.BIGINT);
        SchemaColumn projectDescription = createColumn("description", AttributeType.VARCHAR);

        projectTable.addColumn(projectId);
        projectTable.addColumn(projectTitle);
        projectTable.addColumn(projectPublic);
        projectTable.addColumn(projectTeamId);
        projectTable.addColumn(projectDescription);

        PrimaryKeyGroup projectPk = new PrimaryKeyGroup("PK_project");
        projectTable.setPrimaryKeyGroup(projectPk);
        projectPk.addColumn(projectId);

        ForeignKeyColumnGroup fkGroup = new ForeignKeyColumnGroup("FK_project_team", teamTable);
        projectTable.addForeignKeyColumnGroup(fkGroup);
        fkGroup.addColumnPair(projectTeamId, teamId);
    }

    private SchemaColumn createColumn(String name, AttributeType type, ConstraintType... types) {
        SchemaColumn col = new SchemaColumn(name, type);
        for (ConstraintType t : types) {
            col.addConstraint(ConstraintFactory.createConstraint(t, null));
        }
        return col;
    }

    private SchemaColumn createColumnWithDefault(String name, AttributeType type, String defaultValue) {
        SchemaColumn col = new SchemaColumn(name, type);
        col.addConstraint(ConstraintFactory.createConstraint(ConstraintType.DEFAULT, defaultValue));
        return col;
    }

    @Test
    @DisplayName("복합 PK가 포함된 테이블을 변환하면 테이블 레벨 PRIMARY KEY 구문이 생성된다")
    void transform_compositePrimaryKey_success() {
        String sql = transformer.transformToSql(new SqlGenerationContext(memberTable, dialect));

        assertThat(sql)
                .contains("CREATE TABLE `member`")
                .contains("CONSTRAINT `PK_member` PRIMARY KEY (`id`, `group_id`)")
                .contains("`email` VARCHAR(255) NOT NULL UNIQUE")
                .contains("`role` VARCHAR(255) DEFAULT 'USER'");
    }

    @Test
    @DisplayName("외래키가 포함된 테이블을 변환하면 ALTER TABLE FOREIGN KEY 구문이 생성된다")
    void transform_foreignKey_success() {
        String sql = transformer.transformToSql(new SqlGenerationContext(projectTable, dialect));

        assertThat(sql)
                .contains("CREATE TABLE `project`")
                .contains("CONSTRAINT `PK_project` PRIMARY KEY (`id`)")
                .contains("ALTER TABLE `project` ADD CONSTRAINT `FK_project_team`")
                .contains("FOREIGN KEY (`team_id`) REFERENCES `team` (`id`);");
    }

    @Test
    @DisplayName("단일 PK, UNIQUE, DEFAULT, NOT NULL이 섞인 테이블도 올바르게 변환된다")
    void transform_mixedConstraints_success() {
        String sql = transformer.transformToSql(new SqlGenerationContext(teamTable, dialect));

        assertThat(sql)
                .contains("CREATE TABLE `team`")
                .contains("CONSTRAINT `PK_team` PRIMARY KEY (`id`)")
                .contains("`code` VARCHAR(255) UNIQUE")
                .contains("`status` VARCHAR(255) DEFAULT 'ACTIVE'")
                .contains("`created_at` TIMESTAMP NOT NULL");
    }
}