package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.WorkSpaceDiagram;

import java.time.LocalDateTime;

public final class RelationalDiagram
        extends WorkSpaceDiagram<RelationalDiagramGraph> {

    RelationalDiagram(
            Long workspaceId,
            RelationalDiagramGraph graph
    ) {
        super(
                workspaceId,
                graph
        );
    }

    @Override
    public DiagramType getDiagramType() {
        return DiagramType.RELATIONAL;
    }
}