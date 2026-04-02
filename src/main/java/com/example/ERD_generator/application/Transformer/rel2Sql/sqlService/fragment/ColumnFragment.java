package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.ConstraintType;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

/**
 * 테이블 내 개별 컬럼의 이름, 데이터 타입, 그리고 컬럼 수준에서 정의 가능한 제약조건을 관리한다.
 * <p>단일 컬럼에 붙는 속성을 SQL로 변환한다.
 */
@RequiredArgsConstructor
public class ColumnFragment {

    private final String name;
    private final String type;
    private final Set<ConstraintType> constraints = new HashSet<>();

    @Setter
    private String defaultValue;

    public void addConstraint(ConstraintType constraint) {
        constraints.add(constraint);
    }
    public void removeConstraint(ConstraintType type) { constraints.remove(type); }

    public String toSql(SqlDialect dialect) {
        StringBuilder sb = new StringBuilder();
        sb.append(dialect.quoteIdentifier(name)).append(" ").append(dialect.mapType(AttributeType.valueOf(type)));
        if (constraints.contains(ConstraintType.NOT_NULL)) sb.append(" NOT NULL");
        if (defaultValue != null) sb.append(" DEFAULT ").append(dialect.formatDefaultValue(type, defaultValue));
        // 단일 UNIQUE/PK는 여기서 처리 (복합인 경우 이미 제거되었을 것)
        if (constraints.contains(ConstraintType.PRIMARY_KEY)) sb.append(" PRIMARY KEY");
        else if (constraints.contains(ConstraintType.UNIQUE_KEY)) sb.append(" UNIQUE");
        return sb.toString();
    }
}
