package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.relationalModel.state.RelationalModelState;
import com.example.ERD_generator.relationalModel.state.RelationalModelStateService;
import com.example.ERD_generator.relationalModel.state.SchemaModelStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 관계형 모델이 현재 스키마(ERD)를 반영하고 있는지 확인하고, 아니면 다시 만든다.
 * 관계형 모델을 읽는 기능(관계 모델 다이어그램, SQL 생성)은 읽기 전에 모두 이 서비스를 거친다.
 * "스키마가 바뀌었으면 다시 만든다"는 판단을 한곳에 두어 기능마다 어긋나지 않게 하기 위해서다.
 */
@Service
@RequiredArgsConstructor
public class RelationalModelFreshnessService {

    private final SchemaModelStateService schemaModelStateService;
    private final RelationalModelStateService relationalModelStateService;
    private final WorkspaceRelationalModelGenerationService relationalModelGenerationService;

    /**
     * 관계형 모델이 현재 스키마 버전에서 만들어졌는지 확인하고, 아니면 다시 만든 뒤 상태를 돌려준다.
     *
     * @param workspaceId 작업 공간 id
     * @return 현재 스키마를 반영한 관계형 모델의 상태 (모델 버전 포함)
     */
    @Transactional
    public RelationalModelState ensureCurrent(Long workspaceId) {
        long schemaVersion = schemaModelStateService.currentVersion(workspaceId);
        RelationalModelState modelState = relationalModelStateService.getOrCreate(workspaceId);

        if (!modelState.isMappedFrom(schemaVersion)) {
            relationalModelGenerationService.regenerate(workspaceId);
            modelState.markRegeneratedFrom(schemaVersion);
        }

        return modelState;
    }
}
