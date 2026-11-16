package com.example.ERD_generator.diagram.application.port.out;

import com.example.ERD_generator.diagram.application.port.in.result.DiagramViewportChanged;
import com.example.ERD_generator.diagram.application.port.in.result.NodeMoved;
import com.example.ERD_generator.diagram.application.port.in.result.RelationalNodeStyleChanged;
import com.example.ERD_generator.diagram.domain.common.change.DiagramViewportChange;
import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;
import com.example.ERD_generator.diagram.domain.relational.change.RelationalNodeStyleChange;
import com.example.ERD_generator.diagram.domain.relational.view.RelationalDiagramView;
import java.util.Optional;

public interface RelationalDiagramRepository {

    Optional<RelationalDiagramView> findByWorkspaceIdAndSourceVersion(
            Long workspaceId,
            long relationalModelVersion
    );

    void save(
            Long workspaceId,
            long relationalModelVersion,
            RelationalDiagramView diagramView
    );

    NodeMoved moveNode(Long workspaceId, NodePositionChange change);

    RelationalNodeStyleChanged changeNodeStyle(Long workspaceId, RelationalNodeStyleChange change);

    DiagramViewportChanged changeViewport(Long workspaceId, DiagramViewportChange change);
}
