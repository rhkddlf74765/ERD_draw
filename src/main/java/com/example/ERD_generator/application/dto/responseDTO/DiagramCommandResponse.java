package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.diagram.DiagramData;
import java.util.List;

public record DiagramCommandResponse(
        String message,
        DiagramData diagram,
        DiagramData relationalDiagram,
        String sqlContent,
        List<Object> repoA,
        List<Object> repoB,
        List<LineStateResponse> lines,
        List<LineMappingSnapshot> lineMappings,
        List<Integer> removedLineNumbers
) {
}
