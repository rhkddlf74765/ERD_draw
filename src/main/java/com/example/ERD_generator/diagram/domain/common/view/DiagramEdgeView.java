package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.edge.AbstractDiagramEdge;

public record DiagramEdgeView(
        String id,
        String from,
        String to,
        EdgeLabelView label,
        String direction,
        DiagramEdgeEndpointView sourceEndpoint,
        DiagramEdgeEndpointView targetEndpoint
) {

    public static DiagramEdgeView from(
            AbstractDiagramEdge<?> edge
    ) {
        return new DiagramEdgeView(
                edge.getId().value(),
                edge.getSourceNodeId().value(),
                edge.getTargetNodeId().value(),
                EdgeLabelView.from(edge.getLabels()),
                edge.getDirection().name(),
                DiagramEdgeEndpointView.from(edge.sourceEndpoint()),
                DiagramEdgeEndpointView.from(edge.targetEndpoint())
        );
    }
}
