package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.result.SchemaCreateResult;
import com.example.ERD_generator.ERDEngine.result.SchemaUpdateResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.BlankLineCreateResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SchemaLineUpsertHandler {

    private final LineSchemaCommandFacade lineSchemaCommandFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final WorkSpaceLineQueryService lineQueryService;

    LineCommandResult upsert(Long workspaceId, UpsertLineRequest request) throws ParseException {
        // content가 비어있는 요청이 들어올 경우 오류 발생
        if (request.isContentBlank()) {
            throw new IllegalArgumentException("You entered empty slot");
        }

        WorkSpaceLine line = lineQueryService.findLineByUpsertRequest(workspaceId, request);
        LineCommandResult blankInsertion = insertBlankIfContentUnchanged(workspaceId, request, line);
        if (blankInsertion != null) {
            return blankInsertion;
        }

        if (line.isEmptySlot()) {
            return createSchemaLine(workspaceId, line, request);
        }

        return updateSchemaLine(line, request);
    }

    private LineCommandResult createSchemaLine(
            Long workspaceId,
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        SchemaCreateResult result = lineSchemaCommandFacade.add(request, line);

        lineEditor.saveLineContent(line, request.content(), resolveIndent(request));
        lineEditor.attachSchemaElement(line, result.createdElementId(), result.createdElement().type());

        BlankLineCreateResult blankResult = lineEditor.insertEmptySlotAfter(workspaceId, line.getLineId());

        return new LineCommandResult.LineCreated(
                true,
                toBlankLineInserted(blankResult)
        );
    }

    private LineCommandResult updateSchemaLine(
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        SchemaUpdateResult result = lineSchemaCommandFacade.update(request, line);

        lineEditor.saveLineContent(line, request.content(), resolveIndent(request));
        lineEditor.attachSchemaElement(line, result.createdElementId(), result.createdElement().type());

        return LineCommandResult.LineUpdated.inPlace(true);
    }

    private LineCommandResult insertBlankIfContentUnchanged(
            Long workspaceId,
            UpsertLineRequest request,
            WorkSpaceLine line
    ) {
        if (!request.hasSameContent(line.getContent())) {
            return null;
        }

        BlankLineCreateResult blankResult = lineEditor.insertEmptySlotAfter(workspaceId, line.getLineId());

        return LineCommandResult.LineUpdated.sameText(toBlankLineInserted(blankResult));
    }

    private int resolveIndent(UpsertLineRequest request) {
        return request.indent() == null ? 0 : request.indent();
    }

    private LineCommandResult.BlankLineInserted toBlankLineInserted(BlankLineCreateResult blankResult) {
        WorkSpaceLine createdLine = blankResult.createdBlankLine();

        // 리밸런싱된 라인 정보들을 DTO 모델로 변환
        List<LineCommandResult.RebalancedLine> rebalancedLines = blankResult.rebalancedLines().stream()
                .map(r -> new LineCommandResult.RebalancedLine(r.lineId(), r.newSortKey()))
                .toList();

        return new LineCommandResult.BlankLineInserted(
                createdLine.getLineId(),
                createdLine.getSortKey().getValue(),
                rebalancedLines
        );
    }
}
