package com.example.ERD_generator.diagram.application.service;

import com.example.ERD_generator.applicationLayer.WorkspaceRelationalModelGenerationService;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.diagram.application.port.in.RelationalDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.application.port.out.RelationalDiagramRepository;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.relational.RelationalDiagram;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import com.example.ERD_generator.relationalModel.state.RelationalModelState;
import com.example.ERD_generator.relationalModel.state.RelationalModelStateService;
import com.example.ERD_generator.relationalModel.state.SchemaModelStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RelationalDiagramService implements RelationalDiagramUseCase {

    private final WorkspaceAccessService workspaceAccessService;
    private final SchemaModelStateService schemaModelStateService;
    private final RelationalModelStateService relationalModelStateService;
    private final WorkspaceRelationalModelGenerationService relationalModelGenerationService;
    private final RelationalModelDiagramProjectionService projectionService;
    private final RelationalDiagramViewAssembler viewAssembler;
    private final RelationalDiagramRepository relationalDiagramRepository;

    @Override
    @Transactional
    public RelationalDiagramView generateDiagram(Long userId, Long workspaceId) {
        workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);

        long schemaVersion = schemaModelStateService.currentVersion(workspaceId);
        RelationalModelState modelState = relationalModelStateService.getOrCreate(workspaceId);

        if (!modelState.isMappedFrom(schemaVersion)) {
            relationalModelGenerationService.regenerate(workspaceId);
            modelState.markRegeneratedFrom(schemaVersion);
        }

        return relationalDiagramRepository
                .findByWorkspaceIdAndSourceVersion(
                        workspaceId,
                        modelState.getRelationalModelVersion()
                )
                .orElseGet(() -> createAndStoreDiagram(
                        workspaceId,
                        modelState.getRelationalModelVersion()
                ));
    }

    private RelationalDiagramView createAndStoreDiagram(
            Long workspaceId,
            long relationalModelVersion
    ) {
        RelationalDiagram diagram = projectionService.project(workspaceId);
        RelationalDiagramView view = viewAssembler.toView(diagram);

        relationalDiagramRepository.save(
                workspaceId,
                relationalModelVersion,
                view
        );

        return view;
    }

    @Override
    @Transactional
    public NodeMoved moveNode(
            Long userId,
            Long workspaceId,
            NodePositionChange change
    ) {
        workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);
        return relationalDiagramRepository.moveNode(workspaceId, change);
    }

    @Override
    @Transactional
    public RelationalNodeStyleChanged changeNodeStyle(
            Long userId,
            Long workspaceId,
            RelationalNodeStyleChange change
    ) {
        workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);
        return relationalDiagramRepository.changeNodeStyle(workspaceId, change);
    }

    @Override
    @Transactional
    public DiagramViewportChanged changeViewport(
            Long userId,
            Long workspaceId,
            DiagramViewportChange change
    ) {
        workspaceAccessService.ensureWorkspaceOwner(userId, workspaceId);
        return relationalDiagramRepository.changeViewport(workspaceId, change);
    }
}
