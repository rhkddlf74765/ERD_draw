package com.example.ERD_generator.diagram.application.port.in;

import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;

public interface RelationalDiagramUseCase {

    RelationalDiagramView generateDiagram(Long userId, Long workspaceId);

    NodeMoved moveNode(
            Long userId,
            Long workspaceId,
            NodePositionChange change
    );

    RelationalNodeStyleChanged changeNodeStyle(
            Long userId,
            Long workspaceId,
            RelationalNodeStyleChange change
    );

    DiagramViewportChanged changeViewport(
            Long userId,
            Long workspaceId,
            DiagramViewportChange change
    );
}
