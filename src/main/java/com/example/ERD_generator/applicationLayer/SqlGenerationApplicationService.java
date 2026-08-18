package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.relationalModel.domain.SchemaTable;
import com.example.ERD_generator.relationalModel.repository.SchemaTableRepository;
import com.example.ERD_generator.relationalModel.snapshot.RelationalModelSnapshot;
import com.example.ERD_generator.relationalModel.transitional.mapper.RelationalModelStateMapper;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalTableState;
import com.example.ERD_generator.sql.application.mapper.RelationalModelToSqlPreparationMapper;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
import com.example.ERD_generator.sql.domain.generation.SqlGenerationEngine;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SqlGenerationApplicationService {

    private SchemaTableRepository schemaTableRepository;
    private RelationalModelStateMapper relationalModelStateMapper;
    private RelationalModelToSqlPreparationMapper relationalModelToSqlPreparationMapper;
    private SqlGenerationEngine sqlGenerationEngine;

    public SqlGenerationApplicationService(
            SchemaTableRepository schemaTableRepository,
            RelationalModelStateMapper stateMapper,
            RelationalModelToSqlPreparationMapper preparationMapper,
            SqlGenerationEngine sqlGenerationEngine
    ) {
        this.schemaTableRepository = schemaTableRepository;
        this.relationalModelStateMapper = stateMapper;
        this.relationalModelToSqlPreparationMapper = preparationMapper;
        this.sqlGenerationEngine = sqlGenerationEngine;
    }

    public SqlGeneratedContent generateSql(Long workspaceId, SqlDialect dialect) {
        List<SchemaTable> tableList = schemaTableRepository.findAllByWorkspaceIdWithDetails(workspaceId);
        List<RelationalTableState> stateList = relationalModelStateMapper.toStates(tableList);
        RelationalModelSnapshot snapshot = RelationalModelSnapshot.from(stateList);
        SqlPreparationContext preparationContext = relationalModelToSqlPreparationMapper.toContext(snapshot);

        return sqlGenerationEngine.execute(preparationContext, dialect);
    }


}
