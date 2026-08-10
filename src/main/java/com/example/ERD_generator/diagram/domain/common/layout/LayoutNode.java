package com.example.ERD_generator.diagram.domain.common.layout;

import com.example.ERD_generator.diagram.domain.common.DiagramNodeType;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.Objects;

public record LayoutNode(
        DiagramNodeId id,
        DiagramNodeType type,
        DiagramPosition currentPosition,
        double width,
        double height
) {

    public LayoutNode {
        Objects.requireNonNull(id);
        Objects.requireNonNull(type);
        Objects.requireNonNull(currentPosition);

        if (!Double.isFinite(width)
                || !Double.isFinite(height)
                || width <= 0
                || height <= 0) {
            throw new IllegalArgumentException(
                    "Layout node size must be positive and finite."
            );
        }
    }

}
