package com.example.ERD_generator.controller.workspace.dto;

import com.example.ERD_generator.diagram.domain.common.view.DiagramView;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import java.util.List;
import java.util.stream.IntStream;

public record WorkspaceEditorLoadResponse(
        Long id,
        String name,
        String sqlDialect,
        boolean practice,
        List<WorkSpaceLinePayload> lines,
        DiagramView erdDiagram
) {
    public static WorkspaceEditorLoadResponse of(
            WorkSpace workSpace,
            List<WorkSpaceLine> orderedLines,
            DiagramView erdDiagram
    ) {
        return new WorkspaceEditorLoadResponse(
                workSpace.getId(),
                workSpace.getName(),
                workSpace.getSqlDialect().name(),
                workSpace.isPractice(),
                toLinePayloads(orderedLines),
                erdDiagram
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
}
