package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.WorkSpaceDiagram;

import java.util.List;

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

    public void addTable(RelationalTableNode node) {
        graph().addTable(node);
    }

    public void addForeignKey(RelationalDiagramEdge edge) {
        graph().addForeignKey(edge);
    }

    public List<RelationalTableNode> tableNodes() {
        return graph().nodes();
    }

    public List<RelationalDiagramEdge> edges() {
        return graph().edges();
    }
}
