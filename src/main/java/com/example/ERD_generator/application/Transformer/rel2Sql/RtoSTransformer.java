package com.example.ERD_generator.application.Transformer.rel2Sql;


import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.application.Transformer.Transformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;

import java.util.List;
import java.util.stream.Collectors;

public class RtoSTransformer implements Transformer<SqlGenerationContext, SqlScript> {

    @Override
    public SqlScript transform(SqlGenerationContext source) {
        SchemaTable table = source.table();
        SqlScript script = new SqlScript(table.getTableName());

        // 1. 모든 컬럼을 순회하며 개별 ColumnFragment 생성
        for (SchemaColumn col : table.getColumns()) {
            ColumnFragment colFrag = new ColumnFragment(col.getName(), col.getType().name());

            // SchemaColumn 내의 단일 제약 조건들을 파편에 추가
            for (Constraint c : col.getConstraints()) {
                if (c.getType() == ConstraintType.DEFAULT) {
                    if (c.getValue() != null && !c.getValue().isEmpty()) {
                        colFrag.setDefaultValue(c.getValue());
                    }
                } else if (c.getType() != ConstraintType.FOREIGN_KEY) {
                    // FK를 제외한 NOT NULL, PK, UNIQUE 등 기본 제약 추가
                    colFrag.addConstraint(c.getType());
                }
            }
            script.addColumnFragment(col.getName(), colFrag);
        }

        // 2. ConstraintBundle 순회하며 복합 제약 및 중복 제거 처리
//        for (ConstraintBundle bundle : table.getConstraintBundles()) {
//            // 번들에 포함된 컬럼 이름들을 순서(position)대로 추출
//            List<String> columnNames = bundle.getColumns().stream()
//                    .map(SchemaColumn::getName)
//                    .collect(Collectors.toList());
//
//            // 번들이 가진 모든 타입(역할)을 순회
//            for (ConstraintType type : bundle.getTypes()) {
//                if (type == ConstraintType.FOREIGN_KEY) {
//                    // FK는 별도의 ALTER 구문 파편들로 처리
//                    processForeignKey(source, bundle, script);
//                } else {
//                    // PK, UNIQUE 등의 경우 각 컬럼 파편에서 단일 제약 제거 (중복 방지)
//                    for (String colName : columnNames) {
//                        ColumnFragment frag = script.getColumnFragment(colName);
//                        if (frag != null) frag.removeConstraint(type);
//                    }
//                    // 번들 제약 파편 추가 (예: PRIMARY KEY (a, b))
//                    script.addBundleFragment(new BundleConstraintFragment(type, columnNames));
//                }
//            }
//        }

        return script;
    }

    /**
     * ConstraintBundle이 FOREIGN_KEY 타입을 가질 때 FkFragment를 생성한다.
     */
    private void processForeignKey(SqlGenerationContext ctx, ConstraintBundle bundle, SqlScript script) {
        // 복합 FK의 경우 모든 컬럼 쌍에 대해 관계를 생성하거나,
        // 문법에 따라 단일 ALTER 문으로 묶을 수 있습니다. 여기서는 파편화 구조에 맞춰 생성한다.
        SchemaTable refTable = bundle.getReferencedTable();
        if (refTable == null) return;

        List<SchemaColumn> currentCols = bundle.getColumns();
        // 참조 테이블의 PK 컬럼들을 가져옴
        List<SchemaColumn> refCols = refTable.getPrimaryKeys();

        // 컬럼 갯수가 맞지 않으면 에러 처리 혹은 스킵
        int count = Math.min(currentCols.size(), refCols.size());

        for (int i = 0; i < count; i++) {
            FkFragment fk = new FkFragment(
                    ctx.table().getTableName(),
                    currentCols.get(i).getName(),
                    refTable.getTableName(),
                    refCols.get(i).getName()
            );
            script.addFkFragment(fk);
        }
    }
}

