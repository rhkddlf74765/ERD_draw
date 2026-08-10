package com.example.ERD_generator.diagram.domain.common.change;

import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.Objects;

public record NodePositionChange(
        DiagramNodeId nodeId,
        DiagramPosition position
) {

    public NodePositionChange {
        Objects.requireNonNull(nodeId);
        Objects.requireNonNull(position);
    }

}
