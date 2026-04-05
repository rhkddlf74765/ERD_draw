package com.example.ERD_generator.application.Transformer.rel2Sql;


import com.example.ERD_generator.ERDEngine.Domain.Constraints.Constraint;
import com.example.ERD_generator.application.Transformer.Transformer;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerationContext;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlGenerator;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.ColumnFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.FkFragment;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.fragment.BundleConstraintFragment;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.relationalModel.domain.ConstraintBundle;
import com.example.ERD_generator.relationalModel.domain.column.SchemaColumn;
import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlScript;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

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

