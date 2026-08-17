package com.example.ERD_generator.sql.application.mapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SqlPreparationContextMapperTest {

    @Test
    @DisplayName("Relational Model의 테이블을 SQL Preparation Table로 변환한다")
    void mapTables() {
    }

    @Test
    @DisplayName("Relational Model의 컬럼 정보를 SQL Preparation Column으로 변환한다")
    void mapColumns() {
    }

    @Test
    @DisplayName("Primary Key 정보를 변환한다")
    void mapPrimaryKey() {
    }

    @Test
    @DisplayName("Composite Primary Key 정보를 변환한다")
    void mapCompositePrimaryKey() {
    }

    @Test
    @DisplayName("UNIQUE 정보를 변환한다")
    void mapUniqueConstraint() {
    }

    @Test
    @DisplayName("Composite UNIQUE 정보를 변환한다")
    void mapCompositeUniqueConstraint() {
    }

    @Test
    @DisplayName("Foreign Key 정보를 변환한다")
    void mapForeignKey() {
    }

    @Test
    @DisplayName("Composite Foreign Key 정보를 변환한다")
    void mapCompositeForeignKey() {
    }

    @Test
    @DisplayName("하나의 컬럼이 여러 constraint에 참가하는 정보를 보존한다")
    void preserveMultipleConstraintMembership() {
    }

    @Test
    @DisplayName("Relational Model에 존재하지 않는 사용자 결정 정보는 UNSPECIFIED로 유지한다")
    void leaveUserDecisionAsUnspecified() {
    }
}