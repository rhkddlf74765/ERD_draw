package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.erd.ErDiagramNode;

public record NodePositionView(
        String nodeId,
        double x,
        double y
) {

    public static NodePositionView from(
            ErDiagramNode node
    ) {
        return new NodePositionView(
                node.getId().value(),
                node.getPosition().x(),
                node.getPosition().y()
        );
    }
}