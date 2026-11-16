package com.example.ERD_generator.diagram.application.port.out;

import com.example.ERD_generator.diagram.domain.erd.ErDiagram;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;

import java.util.Optional;

public interface ErDiagramRepository {

    Optional<ErDiagram> findByWorkspaceId(
            Long workspaceId
    );

    ErDiagram getOrCreateByWorkspaceId(
            Long workspaceId
    );

    void save(
            ErDiagram diagram
    );

    void applyStructureChange(
            Long workspaceId,
            DiagramStructureChanged changed,
            ErDiagram diagram
    );

    Optional<DiagramView> findViewByWorkspaceId(
            Long workspaceId
    );

    void updateNodePosition(
            Long workspaceId,
            DiagramNodeId nodeId,
            DiagramPosition position
    );

    void updateViewport(
            Long workspaceId,
            DiagramViewportView viewport
    );
}
