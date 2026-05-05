package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.application.Transformer.rel2Sql.sqlService.SqlDialectType;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.user.WorkSpace;
import com.example.ERD_generator.user.WorkSpaceLine;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        List<WorkSpaceLinePayload> deduplicatedLines = deduplicateLines(workSpace.getLines());
        return new WorkSpaceResponse(
                workSpace.getId(),
                workSpace.getName(),
                deduplicatedLines,
                workSpace.isSelected(),
                workSpace.getSqlDialect() == null ? SqlDialectType.MYSQL.name() : workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString(),
                lineMappings == null ? List.of() : List.copyOf(lineMappings),
                DiagramResponse.from(workSpace.getErdDiagram()),
                DiagramResponse.from(workSpace.getRelationalDiagram())
        );
    }

    private static List<WorkSpaceLinePayload> deduplicateLines(List<WorkSpaceLine> lines) {
        if (lines == null || lines.isEmpty()) {
            return List.of();
        }

        Map<Integer, WorkSpaceLinePayload> lineByNumber = new LinkedHashMap<>();
        lines.stream()
                .sorted(Comparator.comparingInt(WorkSpaceLine::getLineNumber))
                .forEach(line -> lineByNumber.putIfAbsent(
                        line.getLineNumber(),
                        new WorkSpaceLinePayload(line.getLineNumber(), line.getContent(), line.getIndent())
                ));

        return List.copyOf(lineByNumber.values());
    }
}
