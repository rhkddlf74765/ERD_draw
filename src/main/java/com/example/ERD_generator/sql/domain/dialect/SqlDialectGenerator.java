package com.example.ERD_generator.sql.domain.dialect;

import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;

import java.util.List;

public interface SqlDialectGenerator {

    SqlDialect dialect();

    List<String> generate(SqlPreparationContext context);

}
