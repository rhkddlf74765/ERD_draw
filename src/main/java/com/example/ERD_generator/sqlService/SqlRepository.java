package com.example.ERD_generator.sqlService;

import org.springframework.stereotype.Repository;

public class SqlRepository {
    private SqlDialectType sqlDialectType;
    private String sqlContent;

    public SqlRepository(SqlDialectType sqlDialectType, String sqlContent) {
        this.sqlDialectType = sqlDialectType;
        this.sqlContent = sqlContent;
    }

    public void save(String sql){
        sqlContent = sql;
    }
}
