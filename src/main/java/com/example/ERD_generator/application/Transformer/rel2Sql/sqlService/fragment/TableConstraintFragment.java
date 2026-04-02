package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;
import com.example.ERD_generator.common.type.ConstraintType;

import java.util.List;
import java.util.stream.Collectors;

public record TableConstraintFragment(ConstraintType type, List<String> columnNames) {
    public String toSql(SqlDialect dialect) {
        String cols = columnNames.stream().map(dialect::quoteIdentifier).collect(Collectors.joining(", "));
        return String.format("%s (%s)", type == ConstraintType.PRIMARY_KEY ? "PRIMARY KEY" : "UNIQUE", cols);
    }
}
