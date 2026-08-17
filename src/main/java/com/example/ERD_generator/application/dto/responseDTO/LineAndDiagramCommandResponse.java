package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.applicationLayer.LineCommandResult;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;

import java.util.Objects;

public record LineAndDiagramCommandResponse(
        LineCommandResult lineResult,
        DiagramStructureChanged diagramResult
) {
    public LineAndDiagramCommandResponse {
        Objects.requireNonNull(lineResult);
        Objects.requireNonNull(diagramResult);
    }
}
