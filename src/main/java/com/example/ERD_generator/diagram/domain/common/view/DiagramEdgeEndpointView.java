package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.edge.DiagramEdgeEndpoint;

public record DiagramEdgeEndpointView(
        String cardinality,
        String participation
) {

    public static DiagramEdgeEndpointView from(
            DiagramEdgeEndpoint endpoint
    ) {
        if (endpoint == null) {
            return empty();
        }

        return new DiagramEdgeEndpointView(
                endpoint.cardinality(),
                endpoint.participation()
        );
    }

    public static DiagramEdgeEndpointView empty() {
        return new DiagramEdgeEndpointView(
                null,
                null
        );
    }
}
