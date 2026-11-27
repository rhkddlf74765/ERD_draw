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
    private final RelationalModelFreshnessService relationalModelFreshnessService;
    private final SqlRelationalModelSnapshotQueryService snapshotQueryService;
    private final RelationalModelToSqlPreparationMapper relationalModelToSqlPreparationMapper;
    private final SqlGenerationEngine sqlGenerationEngine;


    /**
     * 작업 공간의 현재 스키마로 SQL을 만든다.
     * 관계형 모델이 스키마 변경을 아직 반영하지 않았으면 먼저 다시 만든다. 예전에는 저장된 관계형 모델을 그대로 읽어,
     * 줄을 입력한 뒤 관계 모델 다이어그램을 열지 않고 SQL을 만들면 예전(또는 빈) 모델로 SQL이 나왔다.
     *
     * @param userId 사용자 id
     * @param workspaceId 작업 공간 id
     * @return 작업 공간 방언으로 만든 SQL
     * @throws com.example.ERD_generator.exception.UnsupportedSqlDialectException 작업 공간 방언의 생성기가 구현되지 않은 경우
     */
    public SqlGeneratedContent generateSql(Long userId, Long workspaceId) {
        WorkSpace workSpace = workspaceAccessService.ensureSelectedWorkspace(
                userId,
                workspaceId
        );

        relationalModelFreshnessService.ensureCurrent(workspaceId);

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
