package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.diagram.domain.ErdDiagram;
import com.example.ERD_generator.diagram.domain.RelationalDiagram;
import java.time.LocalDateTime;

public record DiagramResponse(
        Long id,
        Long workspaceId,
        Long version,
        String createdAt,
        String updatedAt,
        DiagramDataResponse diagramData
) {
    public static DiagramResponse from(ErdDiagram diagram) {
        return fromWorkspaceDiagram(
                diagram == null ? null : diagram.getId(),
                diagram == null ? null : diagram.getWorkspaceId(),
                diagram == null ? null : diagram.getVersion(),
                diagram == null ? null : diagram.getCreatedAt(),
                diagram == null ? null : diagram.getUpdatedAt(),
                diagram == null ? null : diagram.getDiagramData()
        );
    }

    public static DiagramResponse from(RelationalDiagram diagram) {
        return fromWorkspaceDiagram(
                diagram == null ? null : diagram.getId(),
                diagram == null ? null : diagram.getWorkspaceId(),
                diagram == null ? null : diagram.getVersion(),
                diagram == null ? null : diagram.getCreatedAt(),
                diagram == null ? null : diagram.getUpdatedAt(),
                diagram == null ? null : diagram.getDiagramData()
        );
    }

    private static DiagramResponse fromWorkspaceDiagram(
            Long id,
            Long workspaceId,
            Long version,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            DiagramData diagramData
    ) {
        if (id == null && workspaceId == null && version == null && createdAt == null && updatedAt == null && diagramData == null) {
            return null;
        }

        return new DiagramResponse(
                id,
                workspaceId,
                version,
                createdAt == null ? null : createdAt.toString(),
                updatedAt == null ? null : updatedAt.toString(),
                DiagramDataResponse.from(diagramData)
        );
    }
}
