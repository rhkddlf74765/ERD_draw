package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;

import java.time.LocalDateTime;

public class SqlResponseDTO {
    private SqlDialectType dialectType;
    private String sql;
    private LocalDateTime generatedAt;
    private String status;

    public SqlResponseDTO(SqlDialectType dialectType, String sql) {
        this.dialectType = dialectType;
        this.sql = sql;
        this.generatedAt = LocalDateTime.now();
        this.status = "SUCCESS";
    }
}
