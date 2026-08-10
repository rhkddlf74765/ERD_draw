package com.example.ERD_generator.diagram.application.port.in.result;

import com.example.ERD_generator.diagram.domain.common.view.NodePositionView;
import com.example.ERD_generator.diagram.domain.common.layout.DiagramLayoutResult;

import java.util.List;
import java.util.Objects;

public record DiagramLayoutRearranged(
        List<NodePositionView> positions
) {

    public DiagramLayoutRearranged {
        positions = List.copyOf(positions);
    }

    public static DiagramLayoutRearranged from(
            DiagramLayoutResult result
    ) {
        Objects.requireNonNull(result);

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
}
