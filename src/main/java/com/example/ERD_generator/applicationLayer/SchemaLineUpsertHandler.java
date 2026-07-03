package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.Domain.SchemaElement;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SchemaLineUpsertHandler {

    private final ErdFacade erdFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final SchemaLineResolver lineResolver;

    SchemaCommandResult upsert(Long workspaceId, UpsertLineRequest request) throws ParseException {
        // content가 비어있는 요청이 들어올 경우 오류 발생
        if (request.isContentBlank()) {
            throw new IllegalArgumentException("You entered empty slot");
        }

        WorkSpaceLine line = lineResolver.resolve(workspaceId, request);
        SchemaCommandResult blankInsertion = insertBlankIfContentUnchanged(workspaceId, request, line);
        if (blankInsertion != null) {
            return blankInsertion;
        }

        if (line.isEmptySlot()) {
            return createSchemaLine(workspaceId, line, request);
        }

        return updateSchemaLine(line, request);
    }

    private SchemaCommandResult createSchemaLine(
            Long workspaceId,
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        SchemaElement element = erdFacade.add(request, line);

        lineEditor.saveLineContent(line, request.content(), request.indent());
        lineEditor.attachSchemaElement(line, element);

        WorkSpaceLine insertedLine = lineEditor.insertEmptySlotAfter(workspaceId, line);

        return new SchemaCommandResult.LineCreated(
                List.of(line.getLineId(), insertedLine.getLineId()),
                List.of(element.getId())
        );
    }

    private SchemaCommandResult updateSchemaLine(
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        Long previousElementId = line.getSchemaElement() == null ? null : line.getSchemaElement().getId();
        SchemaElement element = erdFacade.update(request, line);

        lineEditor.saveLineContent(line, request.content(), request.indent());
        lineEditor.attachSchemaElement(line, element);

        List<Long> removedElementIds = previousElementId != null && !previousElementId.equals(element.getId())
                ? List.of(previousElementId)
                : List.of();

        return new SchemaCommandResult.LineUpdated(
                List.of(line.getLineId()),
                List.of(element.getId()),
                removedElementIds
        );
    }

    private SchemaCommandResult insertBlankIfContentUnchanged(
            Long workspaceId,
            UpsertLineRequest request,
            WorkSpaceLine line
    ) {
        if (!request.hasSameContent(line.getContent())) {
            return null;
        }

        WorkSpaceLine insertedLine = lineEditor.insertEmptySlotAfter(workspaceId, line);
        return new SchemaCommandResult.BlankLineInserted(List.of(insertedLine.getLineId()));
    }
}
