package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.change.NodePositionChange;

public record NodeMoved(
        String nodeId,
        double x,
        double y
) {

    public static NodeMoved from(
            NodePositionChange change
    ) {
        return new NodeMoved(
                change.nodeId().value(),
                change.position().x(),
                change.position().y()
        );
    }
}