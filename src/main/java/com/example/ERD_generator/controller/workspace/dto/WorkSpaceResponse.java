package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.user.workSpace.WorkSpace;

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
    public static WorkSpaceResponse from(WorkSpace workSpace, List<LineMappingSnapshot> lineMappings) {
        return full(workSpace, lineMappings);
    }

    public static WorkSpaceResponse full(WorkSpace workSpace, List<LineMappingSnapshot> lineMappings) {
        return new WorkSpaceResponse(
                workSpace.getId(),
                workSpace.getName(),
                List.of(),
                workSpace.isSelected(),
                workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL.name() : workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString(),
                lineMappings == null ? List.of() : List.copyOf(lineMappings),
                null,
                null
        );
    }

    public static WorkSpaceResponse selection(WorkSpace workSpace) {
        return new WorkSpaceResponse(
                workSpace.getId(),
                workSpace.getName(),
                List.of(),
                workSpace.isSelected(),
                workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL.name() : workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString(),
                List.of(),
                null,
                null
        );
    }
}
