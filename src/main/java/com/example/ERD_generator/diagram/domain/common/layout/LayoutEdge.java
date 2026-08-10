package com.example.ERD_generator.diagram.domain.common.layout;

import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.Objects;

public record LayoutEdge(
        DiagramNodeId from,
        DiagramNodeId to
) {
    public LayoutEdge {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
    }
}
