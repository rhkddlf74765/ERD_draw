package com.example.ERD_generator.application.dto.responseDTO;

import com.example.ERD_generator.applicationLayer.LineCommandResult;
import com.example.ERD_generator.diagram.DiagramSyncResult;

public record LineAndDiagramCommandResponse<T extends LineCommandResult>(
        String commandType,            // "BLANK_INSERTED", "LINE_CREATED", "LINE_UPDATED", "LINE_DELETED"
        T lineResult,                  // LineCommandResult sealed 구현체 중 하나
        DiagramSyncResult diagramResult // 다이어그램 변경 결과 (영향이 없으면 empty)
) {
    public static <T extends LineCommandResult> LineAndDiagramCommandResponse<T> of(
            T lineResult,
            DiagramSyncResult diagramResult
    ) {
        String type = lineResult.getClass().getSimpleName().toUpperCase();
        return new LineAndDiagramCommandResponse<>(type, lineResult, diagramResult);
    }
}

