package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.BlankLineCreateResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 라인 기반 schema command 유스케이스의 외부 진입점이다.
 */
@Service
@RequiredArgsConstructor
public class LineSchemaCommandService {

    private final LineSchemaCommandFacade lineSchemaCommandFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final WorkSpaceLineQueryService lineQueryService;
    private final DiagramService diagramService;

    // =========================================================================
    // 1. Line Delete UseCase
    // =========================================================================

    /**
     * 라인 삭제 요청을 받아 스키마 및 라인을 삭제하고, 다이어그램 변경 결과를 포함한 응답을 반환한다.
     */
    @Transactional
    public DiagramCommandResponse deleteLine(Long workspaceId, DeleteLineRequest request) {
        WorkSpaceLine line = lineQueryService.findLineById(workspaceId, request.lineId());

        LineCommandResult lineResult = line.isEmptySlot()
                ? deleteEmptyLine(line)
                : deleteBoundLine(workspaceId, line);

        // 동기적 다이어그램 수정 후 DTO 자체 정적 팩토리 메서드로 결과 조립 (Assembler 제거)
        return DiagramCommandResponse.of(workspaceId, lineResult, diagramService.getDiagramInfo(workspaceId));
    }

    private LineCommandResult deleteEmptyLine(WorkSpaceLine line) {
        lineEditor.deleteLine(line);
        return new LineCommandResult.LineDeleted(List.of(line.getLineId()));
    }

    private LineCommandResult deleteBoundLine(Long workspaceId, WorkSpaceLine line) {
        SchemaDeleteResult result = lineSchemaCommandFacade.delete(workspaceId, line);

        result.deletedLineIds().forEach(lineId -> lineEditor.deleteLine(workspaceId, lineId));

        return new LineCommandResult.LineDeleted(result.deletedLineIds());
    }

    // =========================================================================
    // 2. Line Upsert UseCase
    // =========================================================================

    /**
     * 라인 생성 및 수정 요청을 처리하고, 다이어그램 변경 결과를 포함한 응답을 반환한다.
     */
    @Transactional
    @MeasureExecutionTime
    public DiagramCommandResponse upsertLine(Long workspaceId, UpsertLineRequest request) throws ParseException {
        if (request.isContentBlank()) {
            throw new IllegalArgumentException("You entered empty slot");
        }

        WorkSpaceLine line = lineQueryService.findLineByUpsertRequest(workspaceId, request);

        // 1) 내용 변경이 없는 경우 (빈 슬롯 삽입)
        LineCommandResult sameTextResult = insertBlankIfContentUnchanged(workspaceId, request, line);
        if (sameTextResult != null) {
            return DiagramCommandResponse.of(workspaceId, sameTextResult, diagramService.getDiagramInfo(workspaceId));
        }

        // 2) 신규 스키마 생성 vs 기존 스키마 수정 분기
        LineCommandResult lineResult = line.isEmptySlot()
                ? createSchemaLine(workspaceId, line, request)
                : updateSchemaLine(line, request);

        return DiagramCommandResponse.of(workspaceId, lineResult, diagramService.getDiagramInfo(workspaceId));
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

    // =========================================================================
    // Helper Methods
    // =========================================================================

    private int resolveIndent(UpsertLineRequest request) {
        return request.indent() == null ? 0 : request.indent();
    }

    private LineCommandResult.BlankLineInserted toBlankLineInserted(BlankLineCreateResult blankResult) {
        WorkSpaceLine createdLine = blankResult.createdBlankLine();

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
