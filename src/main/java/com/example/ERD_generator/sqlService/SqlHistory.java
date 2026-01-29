package com.example.ERD_generator.sqlService;

public class SqlHistory {

    private SqlDialectType sqlDialectType;
    private String sqlContent;

    public SqlHistory(SqlDialectType sqlDialectType, String sqlContent) {
        this.sqlDialectType = sqlDialectType;
        this.sqlContent = sqlContent;
    }

    public void save(String sql){
        sqlContent = sql;
    }

}
