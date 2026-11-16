package com.example.ERD_generator.diagram.domain.relational;

import com.example.ERD_generator.diagram.domain.common.DiagramType;
import com.example.ERD_generator.diagram.domain.common.graph.AbstractDiagramGraph;

import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeShape;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalNodeStylePolicy;
import com.example.ERD_generator.diagram.domain.relational.style.RelationalTableStyle;

import java.util.List;

public class RelationalDiagramGraph
        extends AbstractDiagramGraph<
        RelationalNodeType,
        RelationalTableNode,
        RelationalDiagramEdge,
        RelationalTableStyle,
        RelationalNodeShape
                > {

    RelationalDiagramGraph(
            List<RelationalTableNode> nodes,
            List<RelationalDiagramEdge> edges,
            RelationalNodeStylePolicy stylePolicy
    ) {
        super(nodes, edges, stylePolicy);
    }

    @Override
    public DiagramType getGraphType() {
        return DiagramType.RELATIONAL;
    }

    @Override
    protected void applyStyleToNode(
            RelationalTableNode node,
            RelationalTableStyle style
    ) {
        node.applyStyle(style);
    }

    void addTable(RelationalTableNode node) {
        addNode(node);
    }

    void addForeignKey(RelationalDiagramEdge edge) {
        addEdge(edge);
    }

}
