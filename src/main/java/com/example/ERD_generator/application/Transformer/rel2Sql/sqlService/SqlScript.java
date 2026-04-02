package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SqlScript {

    private final String tableName;

    private final Map<String, ColumnFragment> columnFragments = new LinkedHashMap<>();

    private final List<BundleConstraintFragment> bundleFragments = new ArrayList<>();
    // 외래키 파편
    private final List<FkFragment> fkFragments = new ArrayList<>();

    public SqlScript(String tableName) {
        this.tableName = tableName;
    }

    public void addColumnFragment(String name, ColumnFragment fragment) {
        columnFragments.put(name, fragment);
    }

    public ColumnFragment getColumnFragment(String name) {
        return columnFragments.get(name);
    }

    public void addBundleFragment(BundleConstraintFragment fragment) {
        bundleFragments.add(fragment);
    }

    public void addFkFragment(FkFragment fragment) {
        fkFragments.add(fragment);
    }

    /**
     * 모든 파편을 모아 하나의 완성된 SQL로 변환 (최종 조립)
     */
    public String assemble(SqlDialect dialect) {
        List<String> innerLines = new ArrayList<>();

        // 1. 컬럼 정의 추가
        columnFragments.values().forEach(f -> innerLines.add(f.toSql(dialect)));

        // 2. 테이블 레벨 제약(복합 PK/Unique) 추가
        bundleFragments.forEach(f -> innerLines.add(f.toSql(dialect)));

        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(dialect.quoteIdentifier(tableName)).append(" (\n");
        sb.append("  ").append(String.join(",\n  ", innerLines));
        sb.append("\n);");

        // 3. 외래키 및 인덱스 (ALTER 구문)
        if (!fkFragments.isEmpty()) {
            sb.append("\n\n-- Foreign Keys\n");
            fkFragments.forEach(f -> sb.append(f.toSql(dialect)).append("\n"));
        }

        return sb.toString();
    }
}
