package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.ERDEngine.result.SchemaMutationResult;
import com.example.ERD_generator.application.dto.responseDTO.LineAndDiagramCommandResponse;
import com.example.ERD_generator.diagram.application.port.in.ErDiagramUseCase;
import com.example.ERD_generator.diagram.application.port.in.result.DiagramStructureChanged;
import com.example.ERD_generator.log.MeasureExecutionTime;
import com.example.ERD_generator.relationalModel.state.SchemaModelStateService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.domain.WorkSpaceLine;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.BlankLineCreateResult;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.DeleteLineRequest;
import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.UpsertLineRequest;
import java.text.ParseException;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 워크스페이스 라인 기반 schema command 유스케이스의 외부 진입점이다.
 */
@Service
@RequiredArgsConstructor
public class SchemaCommandOrchestrator {

    private final LineSchemaCommandFacade lineSchemaCommandFacade;
    private final WorkSpaceLineEditor lineEditor;
    private final WorkSpaceLineQueryService lineQueryService;

    private final ErDiagramUseCase erDiagramUseCase;
    private final SchemaModelStateService schemaModelStateService;

    // =========================================================================
    // 1. Line Delete UseCase
    // =========================================================================

    /**
     * 라인 삭제 요청을 받아 스키마 및 라인을 삭제하고, 다이어그램 변경 결과를 포함한 응답을 반환한다.
     */
    @Transactional
    public LineAndDiagramCommandResponse deleteLine(Long workspaceId, DeleteLineRequest request) {
        WorkSpaceLine line = lineQueryService.findLineById(workspaceId, request.lineId());

        if (line.isEmptySlot()) {
            LineCommandResult lineResult = deleteEmptyLine(line);
            return new LineAndDiagramCommandResponse(
                    lineResult,
                    DiagramStructureChanged.empty()
            );
        }

        SchemaMutationResult.SchemaDeleteResult mutation = lineSchemaCommandFacade.delete(
                workspaceId,
                line
        );

        LineCommandResult lineResult = applyDeleteToLines(
                workspaceId,
                mutation
        );

        DiagramStructureChanged diagramResult = erDiagramUseCase.applySchemaMutation(
                workspaceId,
                mutation
        );

        schemaModelStateService.markChanged(workspaceId);

        return new LineAndDiagramCommandResponse(
                lineResult,
                diagramResult
        );
    }

    private LineCommandResult deleteEmptyLine(WorkSpaceLine line) {
        String deletedLineId = line.getLineId();
        Optional<WorkSpaceLine> createdBlankLine = lineEditor.deleteLine(line);

        return new LineCommandResult.LineDeleted(
                List.of(deletedLineId),
                createdBlankLine
                        .map(this::toBlankLineInserted)
                        .orElse(null)
        );
    }

    private LineCommandResult applyDeleteToLines(Long workspaceId, SchemaMutationResult.SchemaDeleteResult mutation) {
        Optional<WorkSpaceLine> createdBlankLine = lineEditor.deleteLines(
                workspaceId,
                mutation.deletedLineIds()
        );

        return new LineCommandResult.LineDeleted(
                mutation.deletedLineIds(),
                createdBlankLine
                        .map(this::toBlankLineInserted)
                        .orElse(null)
        );
    }

    // =========================================================================
    // 2. Line Upsert UseCase
    // =========================================================================

    /**
     * 라인 생성 및 수정 요청을 처리하고, 다이어그램 변경 결과를 포함한 응답을 반환한다.
     */
    @Transactional
    @MeasureExecutionTime
    public LineAndDiagramCommandResponse upsertLine(Long workspaceId, UpsertLineRequest request) throws ParseException {
        if (request.isContentBlank()) {
            throw new IllegalArgumentException("You entered empty slot");
        }

        WorkSpaceLine line = lineQueryService.findLineByUpsertRequest(workspaceId, request);

        // 1) 내용 변경이 없는 경우 (빈 슬롯 삽입)
        LineCommandResult sameTextResult = insertBlankIfContentUnchanged(workspaceId, request, line);

        if (sameTextResult != null) {
            return new LineAndDiagramCommandResponse(
                    sameTextResult,
                    DiagramStructureChanged.empty()
            );
        }

        if (line.isEmptySlot()) {
            return createSchemaLine(
                    workspaceId,
                    line,
                    request
            );
        }

        return updateSchemaLine(
                workspaceId,
                line,
                request
        );
    }

    private LineAndDiagramCommandResponse createSchemaLine(
            Long workspaceId,
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        SchemaMutationResult.SchemaCreateResult mutation = lineSchemaCommandFacade.add(request, line);

        lineEditor.saveLineContent(line, request.content(), resolveIndent(request));

        lineEditor.attachSchemaElement(line, mutation.createdElementId(), mutation.createdElement().type());

        BlankLineCreateResult blankResult = lineEditor.insertEmptySlotAfter(workspaceId, line.getLineId());

        LineCommandResult lineResult = new LineCommandResult.LineCreated(
                true,
                toBlankLineInserted(blankResult)
        );

        DiagramStructureChanged diagramResult = erDiagramUseCase.applySchemaMutation(
                workspaceId,
                mutation
        );

        schemaModelStateService.markChanged(workspaceId);

        return new LineAndDiagramCommandResponse(
                lineResult,
                diagramResult
        );
    }

    private LineAndDiagramCommandResponse updateSchemaLine(
            Long workspaceId,
            WorkSpaceLine line,
            UpsertLineRequest request
    ) throws ParseException {
        SchemaMutationResult.SchemaUpdateResult mutation = lineSchemaCommandFacade.update(request, line);

        LineCommandResult lineResult = applyUpdateToLines(
                workspaceId,
                line,
                request,
                mutation
        );

        DiagramStructureChanged diagramResult = erDiagramUseCase.applySchemaMutation(
                workspaceId,
                mutation
        );

        schemaModelStateService.markChanged(workspaceId);

        return new  LineAndDiagramCommandResponse(
                lineResult,
                diagramResult
        );
    }

    private LineCommandResult applyUpdateToLines(
            Long workspaceId,
            WorkSpaceLine line,
            UpsertLineRequest request,
            SchemaMutationResult.SchemaUpdateResult mutation
    ) {
        lineEditor.saveLineContent(line, request.content(), resolveIndent(request));
        lineEditor.attachSchemaElement(line, mutation.createdElementId(), mutation.createdElement().type());

        if (mutation.replaced()) {
            return applyReplaceToLines(workspaceId, line, mutation);
        }

        return LineCommandResult.LineUpdated.inPlace(true);
    }

    private LineCommandResult applyReplaceToLines(
            Long workspaceId,
            WorkSpaceLine retainedLine,
            SchemaMutationResult.SchemaUpdateResult mutation
    ) {
        List<String> deletedLineIds = lineSchemaCommandFacade.findDeletedLineIdsForReplace(
                workspaceId,
                mutation.removedElementIds(),
                retainedLine.getLineId()
        );

        lineEditor.deleteLines(workspaceId, deletedLineIds);

        return LineCommandResult.LineUpdated.replace(true, deletedLineIds);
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

    private LineCommandResult.BlankLineInserted toBlankLineInserted(WorkSpaceLine line) {
        return new LineCommandResult.BlankLineInserted(
                line.getLineId(),
                line.getSortKey().getValue(),
                List.of()
        );
    }
}
