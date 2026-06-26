package com.example.ERD_generator.diagram;

import com.example.ERD_generator.diagram.domain.DiagramData;

import java.util.List;

public record DiagramMutationResult(
        DiagramData patch,
        List<String> removedNodeIds
) {
}
