package com.example.ERD_generator.diagram.domain.common.view;

import com.example.ERD_generator.diagram.domain.common.graph.AbstractDiagramGraph;
import com.example.ERD_generator.diagram.domain.erd.ErDiagram;

import java.util.List;

public record DiagramView(
        List<DiagramNodeView> nodes,
        List<DiagramEdgeView> edges,
        DiagramViewportView viewport
) {

    public DiagramView(
            List<DiagramNodeView> nodes,
            List<DiagramEdgeView> edges
    ) {
        this(
                nodes,
                edges,
                DiagramViewportView.DEFAULT
        );
    }

    public DiagramView {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
        if (viewport == null) {
            viewport = DiagramViewportView.DEFAULT;
        }
    }

    public static DiagramView from(
            AbstractDiagramGraph<?, ?, ?, ?, ?> graph
    ) {
        return new DiagramView(
                graph.nodes()
                        .stream()
                        .map(DiagramNodeView::from)
                        .toList(),

                graph.edges()
                        .stream()
                        .map(DiagramEdgeView::from)
                        .toList()
        );
    }
}
