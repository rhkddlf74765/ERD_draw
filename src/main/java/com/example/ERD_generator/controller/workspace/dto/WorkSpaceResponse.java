package com.example.ERD_generator.controller.workspace.dto;


import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.List;
import java.util.stream.IntStream;

public record WorkSpaceResponse(
        Long id,
        String name,
        List<WorkSpaceLinePayload> lines,
        boolean selected,
        String sqlDialect,
        String createdAt,
        String updatedAt,
        List<LineMappingSnapshot> lineMappings,
        DiagramView erdDiagram,
        DiagramView relationalDiagram
) {
    public static WorkSpaceResponse full(WorkSpace workSpace, List<WorkSpaceLine> orderedLines) {
        return new WorkSpaceResponse(
                workSpace.getId(),
                workSpace.getName(),
                toLinePayloads(orderedLines),
                workSpace.isSelected(),
                workSpace.getSqlDialect().name(),
                workSpace.getCreatedAt() == null ? null : workSpace.getCreatedAt().toString(),
                workSpace.getUpdatedAt() == null ? null : workSpace.getUpdatedAt().toString(),
                toLineMappings(orderedLines),
                null,
                null
        );
    }

    private static List<WorkSpaceLinePayload> toLinePayloads(List<WorkSpaceLine> orderedLines) {
        if (orderedLines == null || orderedLines.isEmpty()) {
            return List.of();
        }

        return IntStream.range(0, orderedLines.size())
                .mapToObj(index -> {
                    WorkSpaceLine line = orderedLines.get(index);
                    return new WorkSpaceLinePayload(
                        line.getLineId(),
                        index + 1,
                        line.getSortKey().getValue(),
                        line.getContent(),
                        line.getIndent()
                    );
                })
                .toList();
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
