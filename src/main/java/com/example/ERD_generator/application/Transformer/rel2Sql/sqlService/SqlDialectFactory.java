package com.example.ERD_generator.application.Transformer.rel2Sql.sqlService;

import org.springframework.stereotype.Component;

@Component
public class SqlDialectFactory {

    public SqlDialect get(SqlDialectType type){
        return switch (type){
            case MYSQL -> new MysqlDialect();
            case POSTGRESQL -> new PostgresDialect();
            default -> throw new UnsupportedOperationException("Unknown dialect type");
        };
    }
}
