package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramEdge;
import com.example.ERD_generator.diagram.domain.DiagramNode;
import java.util.List;

public record DiagramSaveRequest(
        DiagramType diagramType,
        List<DiagramNode> nodes,
        List<DiagramEdge> edges
) {
}
