package com.example.ERD_generator.diagram.domain.relational.view;

import com.example.ERD_generator.diagram.domain.common.view.DiagramEdgeView;
import com.example.ERD_generator.diagram.domain.common.view.DiagramViewportView;

import java.util.List;

public record RelationalDiagramView(
        List<RelationalTableNodeView> nodes,
        List<DiagramEdgeView> edges,
        DiagramViewportView viewport
) {

    public RelationalDiagramView {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
        if (viewport == null) {
            viewport = DiagramViewportView.DEFAULT;
        }
    }
}
