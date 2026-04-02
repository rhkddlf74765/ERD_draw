package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 두 개 이상의 컬럼이 결합되어 발생하는 테이블 수준(Table-level)의 제약조건을 담당한다.
 * <p>UNIQUE (col_a, col_b)나 PRIMARY KEY (id, version)와 같이 여러 식별자를 묶어서 선언하는 구문을 생성한다.
 * <p>ColumnFragment에서 제거된 단일 제약들을 모아 테이블 정의의 마지막 부분에 배치되는 조각을 만든다.
 */
public record BundleConstraintFragment(ConstraintType type, List<String> columnNames) {
    public String toSql(SqlDialect dialect) {
        String cols = columnNames.stream().map(dialect::quoteIdentifier).collect(Collectors.joining(", "));
        return String.format("%s (%s)", type == ConstraintType.PRIMARY_KEY ? "PRIMARY KEY" : "UNIQUE", cols);
    }
}
