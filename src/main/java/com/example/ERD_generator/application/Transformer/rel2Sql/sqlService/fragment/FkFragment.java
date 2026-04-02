package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;

public record FkFragment(String tableName, String colName, String refTable, String refCol) {
    public String toSql(SqlDialect dialect) {
        return String.format("ALTER TABLE %s ADD CONSTRAINT %s FOREIGN KEY (%s) REFERENCES %s (%s);",
                dialect.quoteIdentifier(tableName),
                dialect.quoteIdentifier("fk_" + tableName + "_" + colName),
                dialect.quoteIdentifier(colName),
                dialect.quoteIdentifier(refTable),
                dialect.quoteIdentifier(refCol));
    }
}
