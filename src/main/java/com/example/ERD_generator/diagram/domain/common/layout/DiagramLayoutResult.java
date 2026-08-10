package com.example.ERD_generator.diagram.domain.common.layout;

import com.example.ERD_generator.diagram.domain.common.view.NodePositionView;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramLayoutRearranged;
import com.example.ERD_generator.diagram.domain.common.DiagramPosition;
import com.example.ERD_generator.diagram.domain.common.node.DiagramNodeId;

import java.util.Map;
import java.util.Objects;

public record DiagramLayoutResult(
        Map<DiagramNodeId, DiagramPosition> positions
) {
    public DiagramLayoutResult {
        Objects.requireNonNull(positions);

        positions.forEach((nodeId, position) -> {
            Objects.requireNonNull(nodeId);
            Objects.requireNonNull(position);
        });

        positions = Map.copyOf(positions);
    }

    public static DiagramLayoutRearranged from(
            DiagramLayoutResult result
    ) {
        return new DiagramLayoutRearranged(
                result.positions()
                        .entrySet()
                        .stream()
                        .map(entry ->
                                new NodePositionView(
                                        entry.getKey().value(),
                                        entry.getValue().x(),
                                        entry.getValue().y()
                                )
                        )
                        .toList()
        );
    }

    public static DiagramLayoutResult empty() {
        return new DiagramLayoutResult(
                Map.of()
        );
    }
}
