package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.List;

public record WorkSpaceResponse(
        Long id,
        String name,
        List<WorkSpaceLinePayload> lines,
        boolean selected,
        String sqlDialect,
        String createdAt,
        String updatedAt,
        List<LineMappingSnapshot> lineMappings,
        DiagramResponse erdDiagram,
        DiagramResponse relationalDiagram
) {
    public static WorkSpaceResponse full(WorkSpace workSpace, List<WorkSpaceLine> orderedLines) {
        return new WorkSpaceResponse(
                workSpace.getId(),
                workSpace.getName(),
                List.of(),
                workSpace.isSelected(),
                workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL.name() : workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString(),
                toLineMappings(orderedLines),
                null,
                null
        );
    }

    private static List<LineMappingSnapshot> toLineMappings(List<WorkSpaceLine> orderedLines) {
        if (orderedLines == null || orderedLines.isEmpty()) {
            return List.of();
        }

        return orderedLines.stream()
                .map(LineMappingSnapshot::from)
                .toList();
    }
}
