package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.relationalModel.snapshot.RelationalModelSnapshot;
import com.example.ERD_generator.sql.application.SqlRelationalModelSnapshotQueryService;
import com.example.ERD_generator.sql.application.mapper.RelationalModelToSqlPreparationMapper;
import com.example.ERD_generator.sql.domain.generation.SqlGeneratedContent;
import com.example.ERD_generator.sql.domain.generation.SqlGenerationEngine;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SqlGenerationApplicationService {

    private final WorkspaceAccessService workspaceAccessService;
    private final SqlRelationalModelSnapshotQueryService snapshotQueryService;
    private final RelationalModelToSqlPreparationMapper relationalModelToSqlPreparationMapper;
    private final SqlGenerationEngine sqlGenerationEngine;


    public SqlGeneratedContent generateSql(Long userId, Long workspaceId) {
        WorkSpace workSpace = workspaceAccessService.ensureSelectedWorkspace(
                userId,
                workspaceId
        );

        RelationalModelSnapshot snapshot =
                snapshotQueryService.loadSnapshot(workspaceId);

        SqlPreparationContext context = relationalModelToSqlPreparationMapper.toContext(
                snapshot
        );

        return sqlGenerationEngine.execute(
                context,
                workSpace.getSqlDialect()
        );
    }


}
