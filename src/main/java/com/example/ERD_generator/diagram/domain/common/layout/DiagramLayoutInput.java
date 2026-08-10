package com.example.ERD_generator.diagram.domain.common.layout;

import java.util.List;
import java.util.Objects;

public record DiagramLayoutInput(
        List<LayoutNode> nodes,
        List<LayoutEdge> edges
) {
    public DiagramLayoutInput {
        Objects.requireNonNull(nodes);
        Objects.requireNonNull(edges);

        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }
}
