package com.example.ERD_generator.application.dto.responseDTO;


import com.example.ERD_generator.sql.domain.dialect.SqlDialect;

import java.time.LocalDateTime;

public class SqlResponseDTO {
    private SqlDialect dialectType;
    private String sql;
    private LocalDateTime generatedAt;
    private String status;

    public SqlResponseDTO(SqlDialect dialectType, String sql) {
        this.dialectType = dialectType;
        this.sql = sql;
        this.generatedAt = LocalDateTime.now();
        this.status = "SUCCESS";
    }
}
