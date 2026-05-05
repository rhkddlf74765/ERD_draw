package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.DiagramEdge;
import com.example.ERD_generator.diagram.DiagramNode;
import java.util.List;

public record DiagramSaveRequest(
        List<DiagramNode> nodes,
        List<DiagramEdge> edges
) {
}
