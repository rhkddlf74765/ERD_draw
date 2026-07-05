package com.example.ERD_generator.application.Transformer.rel2Sql;


import com.example.ERD_generator.application.Transformer.Transformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerator;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RtoSTransformer implements Transformer<SqlGenerationContext, SqlScript> {

    private final SqlGenerator sqlGenerator;

    @Override
    public SqlScript transform(SqlGenerationContext source) {
        return sqlGenerator.generate(source);
    }

    public String transformToSql(SqlGenerationContext source) {
        return transform(source).toSql();
    }
}

