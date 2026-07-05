package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SchemaLineDeleteHandler {

    private final ErdFacade erdFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final WorkSpaceLineQueryService lineQueryService;

    SchemaCommandResult delete(Long workspaceId, DeleteLineRequest request) {
        WorkSpaceLine line = lineQueryService.findLineById(workspaceId, request.lineId());

        if (line.isEmptySlot()) {
            return deleteEmptyLine(workspaceId, line);
        }

        return deleteBoundLine(workspaceId, line);
    }

    private SchemaCommandResult deleteEmptyLine(Long workspaceId, WorkSpaceLine line) {
        int removedLineNumber = lineQueryService.resolveDisplayLineNumber(workspaceId, line.getLineId());

        lineEditor.deleteLine(line);

        return new SchemaCommandResult.LineDeleted(
                List.of(removedLineNumber),
                List.of(line.getLineId()),
                List.of()
        );
    }

    private SchemaCommandResult deleteBoundLine(Long workspaceId, WorkSpaceLine line) {
        Long rootElementId = line.getSchemaElement().getId();
        Set<Long> affectedElementIds = erdFacade.collectAffectedElementIds(rootElementId);
        List<WorkSpaceLine> affectedLines = lineQueryService.findLinesByElementIds(workspaceId, affectedElementIds);

        List<Integer> removedLineNumbers = affectedLines.stream()
                .map(affectedLine -> lineQueryService.resolveDisplayLineNumber(workspaceId, affectedLine.getLineId()))
                .sorted()
                .toList();

        List<String> removedLineIds = affectedLines.stream()
                .map(WorkSpaceLine::getLineId)
                .toList();

        List<Long> removedElementIds = erdFacade.deleteByElementId(rootElementId).deletedElementIds();
        affectedLines.forEach(lineEditor::deleteLine);

        return new SchemaCommandResult.LineDeleted(
                removedLineNumbers,
                removedLineIds,
                removedElementIds
        );
    }
}
