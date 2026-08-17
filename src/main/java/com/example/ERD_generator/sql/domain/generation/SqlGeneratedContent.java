package com.example.ERD_generator.sql.domain.generation;

import com.example.ERD_generator.sql.domain.dialect.SqlDialect;

import java.util.List;

public record SqlGeneratedContent(
        SqlDialect sqlDialect,
        List<String> statements
) {
}
