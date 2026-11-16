package com.example.ERD_generator.diagram.domain.erd;

import com.example.ERD_generator.diagram.domain.common.edge.AbstractDiagramEdge;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;
import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeId;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeDirection;
import com.example.ERD_generator.diagram.domain.common.edge.EdgeLabels;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;
import com.example.ERD_generator.diagram.domain.erd.style.ErdEdgeStyle;

import java.util.Objects;

public final class ErDiagramEdge
        extends AbstractDiagramEdge<
        ErdEdgeStyle
                > {

    private final DiagramEdgeEndpoint sourceEndpoint;
    private final DiagramEdgeEndpoint targetEndpoint;

    ErDiagramEdge(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            ErdEdgeStyle style
    ) {
        this(
                id,
                sourceNodeId,
                targetNodeId,
                direction,
                labels,
                style,
                DiagramEdgeEndpoint.empty(),
                DiagramEdgeEndpoint.empty()
        );
    }

    ErDiagramEdge(
            DiagramEdgeId id,
            DiagramNodeId sourceNodeId,
            DiagramNodeId targetNodeId,
            EdgeDirection direction,
            EdgeLabels labels,
            ErdEdgeStyle style,
            DiagramEdgeEndpoint sourceEndpoint,
            DiagramEdgeEndpoint targetEndpoint
    ) {
        super(
                id,
                sourceNodeId,
                targetNodeId,
                direction,
                labels,
                style
        );

        this.sourceEndpoint =
                Objects.requireNonNull(sourceEndpoint);
        this.targetEndpoint =
                Objects.requireNonNull(targetEndpoint);
    }

    void applyStyle(
            ErdEdgeStyle style
    ) {
        changeStyle(style);
    }

    @Override
    public DiagramEdgeEndpoint sourceEndpoint() {
        return sourceEndpoint;
    }

    @Override
    public DiagramEdgeEndpoint targetEndpoint() {
        return targetEndpoint;
    }
}
