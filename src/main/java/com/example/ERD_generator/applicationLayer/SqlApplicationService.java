package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.Transformer.RtoSTransformer;
import com.example.ERD_generator.application.dto.responseDTO.SqlResponseDTO;
import com.example.ERD_generator.relationalModel.repository.RelationalRepository;
import com.example.ERD_generator.sqlService.SqlDialect;
import com.example.ERD_generator.sqlService.SqlDialectFactory;
import com.example.ERD_generator.sqlService.SqlDialectType;
import com.example.ERD_generator.sqlService.SqlRepository;
import org.springframework.stereotype.Service;

@Service
public class SqlApplicationService {

    private final RelationalRepository relationalRepository;
    private final SqlDialectFactory sqlDialectFactory;

    public SqlApplicationService(RelationalRepository relationalRepository,SqlDialectFactory sqlDialectFactory) {
        this.relationalRepository = relationalRepository;
        this.sqlDialectFactory = sqlDialectFactory;
    }

    public SqlResponseDTO convertToSql(SqlDialectType sqlDialectType) {
        SqlDialect dialect = sqlDialectFactory.get(sqlDialectType);

        RtoSTransformer transformer = new RtoSTransformer(dialect);
        String generatedSql = transformer.transform(relationalRepository);

        SqlRepository repo = new SqlRepository(sqlDialectType, generatedSql);

        return new SqlResponseDTO(sqlDialectType, generatedSql);
    }
}
