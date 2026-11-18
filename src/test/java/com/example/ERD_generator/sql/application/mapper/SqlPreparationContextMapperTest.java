package com.example.ERD_generator.sql.application.mapper;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("관계형 모델의 SQL 준비 컨텍스트 변환")
class SqlPreparationContextMapperTest {

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Relational Model의 테이블을 SQL Preparation Table로 변환한다")
    void mapTables() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Relational Model의 컬럼 정보를 SQL Preparation Column으로 변환한다")
    void mapColumns() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Primary Key 정보를 변환한다")
    void mapPrimaryKey() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Composite Primary Key 정보를 변환한다")
    void mapCompositePrimaryKey() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("UNIQUE 정보를 변환한다")
    void mapUniqueConstraint() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Composite UNIQUE 정보를 변환한다")
    void mapCompositeUniqueConstraint() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Foreign Key 정보를 변환한다")
    void mapForeignKey() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Composite Foreign Key 정보를 변환한다")
    void mapCompositeForeignKey() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("하나의 컬럼이 여러 constraint에 참가하는 정보를 보존한다")
    void preserveMultipleConstraintMembership() {
    }

    @Test
    @Disabled("뼈대: 구현 예정")
    @DisplayName("Relational Model에 존재하지 않는 사용자 결정 정보는 UNSPECIFIED로 유지한다")
    void leaveUserDecisionAsUnspecified() {
    }
}