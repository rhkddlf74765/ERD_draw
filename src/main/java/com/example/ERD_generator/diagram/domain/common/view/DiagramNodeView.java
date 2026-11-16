package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.node.AbstractDiagramNode;

import java.util.Objects;

public record DiagramNodeView(
        String id,
        String name,
        double x,
        double y,
        String type,
        DiagramNodeStyleView style,
        boolean labelUnderline
) {

    public DiagramNodeView(
            String id,
            String name,
            double x,
            double y,
            String type,
            DiagramNodeStyleView style
    ) {
        this(
                id,
                name,
                x,
                y,
                type,
                style,
                false
        );
    }

    public static DiagramNodeView from(
            AbstractDiagramNode<?, ?> node
    ) {
        Objects.requireNonNull(node);

        return new DiagramNodeView(
                node.getId().value(),
                node.displayName(),
                node.getPosition().x(),
                node.getPosition().y(),
                node.getNodeType().toString(),
                DiagramNodeStyleView.from(
                        node.getStyle()
                ),
                node.isIdentifier()
        );
    }

}
