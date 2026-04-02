package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialect;

/**
 * 외래키(Foreign Key) 관계를 정의하며, 참조 무결성을 유지하기 위한 정보를 담는다.
 * <p>ALTER TABLE 구문을 사용하여 외래키 제약조건을 생성한다.
 */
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
