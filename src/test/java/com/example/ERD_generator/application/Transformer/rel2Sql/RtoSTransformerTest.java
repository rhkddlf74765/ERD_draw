package com.example.ERD_generator.application.Transformer.rel2Sql;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.MysqlDialect;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import com.example.ERD_generator.common.ConstraintFactory;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.ConstraintColumn;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


//public class RtoSTransformerTest {
//
//    private RtoSTransformer transformer;
//    private MysqlDialect dialect;
//    private SchemaTable memberTable;
//    private SchemaTable teamTable;
//    private SchemaTable projectTable;
//
//    @BeforeEach
//    void setUp() {
//        transformer = new RtoSTransformer();
//        dialect = new MysqlDialect();
//
//        // 1. Team 테이블 생성 (부모)
//        teamTable = new SchemaTable("team", 1L);
//        teamTable.addColumn(createColumn("id", AttributeType.BIGINT, ConstraintType.PRIMARY_KEY, ConstraintType.NOT_NULL));
//        teamTable.addColumn(createColumn("name", AttributeType.VARCHAR, ConstraintType.NOT_NULL));
//        teamTable.addColumn(createColumnWithDefault("status", AttributeType.VARCHAR, "ACTIVE"));
//        teamTable.addColumn(createColumn("code", AttributeType.VARCHAR, ConstraintType.UNIQUE_KEY));
//        teamTable.addColumn(createColumn("created_at", AttributeType.TIMESTAMP, ConstraintType.NOT_NULL));
//
//        // 2. Member 테이블 생성 (복합 PK 포함)
//        memberTable = new SchemaTable("member", 1L);
//        memberTable.addColumn(createColumn("id", AttributeType.BIGINT, ConstraintType.PRIMARY_KEY));
//        memberTable.addColumn(createColumn("group_id", AttributeType.BIGINT, ConstraintType.PRIMARY_KEY)); // 복합 PK 형성
//        memberTable.addColumn(createColumn("email", AttributeType.VARCHAR, ConstraintType.UNIQUE_KEY, ConstraintType.NOT_NULL));
//        memberTable.addColumn(createColumnWithDefault("role", AttributeType.VARCHAR, "USER"));
//        memberTable.addColumn(createColumn("age", AttributeType.INT, ConstraintType.NOT_NULL));
//
//        // 3. Project 테이블 생성 및 FK 설정
//        projectTable = new SchemaTable("project", 1L);
//        projectTable.addColumn(createColumn("id", AttributeType.BIGINT, ConstraintType.PRIMARY_KEY));
//        projectTable.addColumn(createColumn("title", AttributeType.VARCHAR, ConstraintType.NOT_NULL));
//        projectTable.addColumn(createColumnWithDefault("is_public", AttributeType.BOOLEAN, "false"));
//        projectTable.addColumn(createColumn("team_id", AttributeType.BIGINT)); // FK용 컬럼
//        projectTable.addColumn(createColumn("description", AttributeType.VARCHAR));
//
//        // FK 번들 수동 추가 (Team 참조)
//        ConstraintBundle fkBundle = new ConstraintBundle("FK_PROJECT_TEAM",
//                List.of(new ConstraintColumn(projectTable.getColumns().get(3), 0))); // team_id 컬럼
////        projectTable.getColumns().get(3).addConstraint(ConstraintFactory.createConstraint(ConstraintType.FOREIGN_KEY, ));
//        fkBundle.addType(ConstraintType.FOREIGN_KEY);
//        projectTable.addTableConstraint(fkBundle);
//    }
//
//    // 테스트 헬퍼 메서드: 일반 제약조건 포함 컬럼 생성
//    private SchemaColumn createColumn(String name, AttributeType type, ConstraintType... types) {
//        SchemaColumn col = new SchemaColumn(name, type);
//        for (ConstraintType t : types) {
//            col.addConstraint(ConstraintFactory.createConstraint(t, null));
//        }
//        return col;
//    }
//
//    // 테스트 헬퍼 메서드: DEFAULT 제약조건 포함 컬럼 생성
//    private SchemaColumn createColumnWithDefault(String name, AttributeType type, String defaultValue) {
//        SchemaColumn col = new SchemaColumn(name, type);
//        col.addConstraint(ConstraintFactory.createConstraint(ConstraintType.DEFAULT, defaultValue));
//        return col;
//    }
//
//    @Test
//    @DisplayName("복합 PK가 포함된 Member 테이블을 변환하면 하단에 PRIMARY KEY 구문이 생성되어야 한다")
//    void transform_CompositePrimaryKey_Success() {
//        // given
//        SqlGenerationContext context = new SqlGenerationContext(memberTable, dialect);
//
//        // when
//        SqlScript script = transformer.transform(context);
//        String sql = script.assemble(dialect);
//
//        // then
//        // 1. 개별 컬럼 정의에서 PK 키워드가 제거되었는지 확인 (중복 방지)
//        assertThat(script.getColumnFragment("id").toSql(dialect)).doesNotContain("PRIMARY KEY");
//        assertThat(script.getColumnFragment("group_id").toSql(dialect)).doesNotContain("PRIMARY KEY");
//
//        // 2. 하단에 복합 PK 구문이 올바른 순서로 생성되었는지 확인
//        assertThat(sql).contains("PRIMARY KEY (`id`, `group_id`)");
//
//        // 3. 기타 제약조건 확인
//        assertThat(sql).contains("`email` VARCHAR(255) NOT NULL UNIQUE");
//        assertThat(sql).contains("`role` VARCHAR(255) DEFAULT 'USER'");
//    }
//
////    @Test
////    @DisplayName("외래키가 포함된 Project 테이블 변환 시 ALTER TABLE 구문이 정확히 생성되어야 한다")
////    void transform_ForeignKey_Success() {
////        // [Given] Team(부모)의 PK가 확실히 설정되었는지 확인
////        assertThat(teamTable.getPrimaryKeys()).isNotEmpty(); //
////
////        SqlGenerationContext context = new SqlGenerationContext(projectTable, dialect);
////
////        // [When]
////        SqlScript script = transformer.transform(context);
////        String sql = script.assemble(dialect);
////
////        // [Then]
////        // 1. 자식 테이블의 컬럼명 확인
////        assertThat(sql).contains("`team_id` BIGINT"); //
////
////        // 2. 부모 테이블(team)의 PK(id)를 정확히 참조하는지 확인
////        // FkFragment는 'fk_테이블명_컬럼명' 형식을 사용함
////        assertThat(sql)
////                .contains("ALTER TABLE `project` ADD CONSTRAINT `fk_project_team_id`") //
////                .contains("FOREIGN KEY (`team_id`) REFERENCES `team` (`id`);"); //
////    }
//
//    @Test
//    @DisplayName("다양한 제약조건이 섞인 Team 테이블의 조립 결과를 검증한다")
//    void transform_FullMixedConstraints_Success() {
//        // [Given]
//        SqlGenerationContext context = new SqlGenerationContext(teamTable, dialect);
//
//        // [When]
//        SqlScript script = transformer.transform(context);
//        String sql = script.assemble(dialect);
//
//        // [Then]
//        // 1. 수정된 SchemaTable 로직에 따라 단일 PK도 번들로 관리됨
//        // 따라서 컬럼 정의 옆에는 PK가 없어야 하고, 하단에 별도 구문으로 존재해야 함
//        assertThat(script.getColumnFragment("id").toSql(dialect)).doesNotContain("PRIMARY KEY"); //
//        assertThat(sql).contains("PRIMARY KEY (`id`)"); //
//
//        // 2. 나머지 제약조건 확인
//        assertThat(sql).contains("`code` VARCHAR(255) UNIQUE"); //
//        assertThat(sql).contains("`status` VARCHAR(255) DEFAULT 'ACTIVE'"); //
//        assertThat(sql).contains("`created_at` TIMESTAMP NOT NULL"); //
//    }
//}