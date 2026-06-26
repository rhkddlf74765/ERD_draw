package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import java.util.List;

public record DiagramDataResponse(
        List<DiagramNode> nodes,
        List<DiagramEdge> edges
) {
    public static DiagramDataResponse from(DiagramData diagramData) {
        if (diagramData == null) {
            return new DiagramDataResponse(List.of(), List.of());
        }

        return new DiagramDataResponse(
                diagramData.getNodes() == null ? List.of() : List.copyOf(diagramData.getNodes()),
                diagramData.getEdges() == null ? List.of() : List.copyOf(diagramData.getEdges())
        );
    }
}
