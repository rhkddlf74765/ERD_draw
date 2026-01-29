package com.example.ERD_generator.sqlService;

import org.springframework.stereotype.Component;

@Component
public class SqlDialectFactory {

    public SqlDialect get(SqlDialectType type){
        return switch (type){
            case MYSQL -> new MysqlDialect();
            case POSTGRESQL -> new PostgresDialect();
            default -> throw new IllegalArgumentException("Unknown dialect type");
        };
    }
}
