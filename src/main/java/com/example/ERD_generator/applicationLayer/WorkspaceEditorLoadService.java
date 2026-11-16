package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.controller.workspace.dto.WorkspaceEditorLoadResponse;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkspaceEditorLoadService {

    private final WorkspaceAccessService workspaceAccessService;
    private final WorkSpaceLineFinder workSpaceLineFinder;
    private final ErDiagramUseCase erDiagramUseCase;

    @Transactional(readOnly = true)
    public WorkspaceEditorLoadResponse load(Long userId, Long workspaceId) {
        WorkSpace workSpace = workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);
        DiagramView erdDiagram = erDiagramUseCase.getDiagram(workspaceId);

        return WorkspaceEditorLoadResponse.of(
                workSpace,
                workSpaceLineFinder.findAllOrdered(workspaceId),
                erdDiagram
        );
    }
}
