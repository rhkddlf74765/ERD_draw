package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.edge.AbstractDiagramEdge;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;

public final class ErDiagramEdge
        extends AbstractDiagramEdge<
        ErdEdgeStyle
                > {

    ErDiagramEdge(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            ErdEdgeStyle style
    ) {
        super(
                id,
                sourceNodeId,
                targetNodeId,
                direction,
                labels,
                style
        );
    }

    void applyStyle(
            ErdEdgeStyle style
    ) {
        changeStyle(style);
    }
}