package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.relationalModel.state.RelationalModelState;
import com.example.ERD_generator.relationalModel.state.RelationalModelStateService;
import com.example.ERD_generator.relationalModel.state.SchemaModelStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalModelRegenerationService implements RelationalModelRegenerationUseCase {

    private final WorkspaceAccessService workspaceAccessService;
    private final SchemaModelStateService schemaModelStateService;
    private final RelationalModelStateService relationalModelStateService;
    private final WorkspaceRelationalModelGenerationService generationService;

    @Override
    @Transactional
    public RelationalModelRegenerationResponse regenerate(Long userId, Long workspaceId) {
        workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);

        long schemaVersion = schemaModelStateService.currentVersion(workspaceId);
        RelationalModelState modelState = relationalModelStateService.getOrCreate(workspaceId);

        if (modelState.isMappedFrom(schemaVersion)) {
            return toResponse(workspaceId, modelState, false);
        }

        generationService.regenerate(workspaceId);
        modelState.markRegeneratedFrom(schemaVersion);

        return toResponse(workspaceId, modelState, true);
    }

    private RelationalModelRegenerationResponse toResponse(
            Long workspaceId,
            RelationalModelState modelState,
            boolean regenerated
    ) {
        return new RelationalModelRegenerationResponse(
                workspaceId,
                modelState.getMappedSchemaVersion(),
                modelState.getRelationalModelVersion(),
                regenerated
        );
    }
}
