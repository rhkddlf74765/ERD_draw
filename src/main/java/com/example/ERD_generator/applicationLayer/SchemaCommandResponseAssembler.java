package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.application.dto.responseDTO.LineCommandSync;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.diagram.DiagramMutationResult;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineQueryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 스키마 command 결과를 클라이언트 응답 DTO로 변환한다.
 * <p>
 * {@link LineSchemaCommandService}가 응답 DTO 조립 책임을 갖지 않도록 라인 동기화 조회와
 * 다이어그램 mutation 적용 후 {@link DiagramCommandResponse} 정적 팩토리를 호출한다.
 */
@Component
@RequiredArgsConstructor
public class SchemaCommandResponseAssembler {

    private final WorkSpaceLineQueryService workSpaceLineQueryService;

    /**
     * 스키마 command 결과를 응답 DTO로 변환한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param result 스키마 command 결과
     * @return 클라이언트 동기화 응답
     */
    public DiagramCommandResponse toResponse(Long workspaceId, LineCommandResult result) {
        if (result instanceof LineCommandResult.BlankLineInserted blankLineInserted) {
            return blankLineInserted(workspaceId, blankLineInserted);
        }
        if (result instanceof LineCommandResult.LineCreated lineCreated) {
            return lineCreated(workspaceId, lineCreated);
        }
        if (result instanceof LineCommandResult.LineUpdated lineUpdated) {
            return lineUpdated(workspaceId, lineUpdated);
        }
        if (result instanceof LineCommandResult.LineDeleted lineDeleted) {
            return lineDeleted(workspaceId, lineDeleted);
        }
        throw new IllegalArgumentException("Unsupported schema command result: " + result);
    }

    private DiagramCommandResponse blankLineInserted(
            Long workspaceId,
            LineCommandResult.BlankLineInserted result
    ) {
        return DiagramCommandResponse.lineOnly(
                "Blank line inserted",
                syncByBlankLineInserted(workspaceId, result),
                false
        );
    }

    private DiagramCommandResponse lineCreated(
            Long workspaceId,
            LineCommandResult.LineCreated result
    ) {
        DiagramMutationResult mutationResult = emptyDiagramMutation();

        return DiagramCommandResponse.schemaChanged(
                "line created",
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                syncByBlankLineInserted(workspaceId, result.nextBlankLine()),
                List.of(),
                false
        );
    }

    private DiagramCommandResponse lineUpdated(
            Long workspaceId,
            LineCommandResult.LineUpdated result
    ) {
        DiagramMutationResult mutationResult = emptyDiagramMutation();

        return DiagramCommandResponse.schemaChanged(
                "line updated",
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                lineUpdateSync(workspaceId, result),
                List.of(),
                false
        );
    }

    private DiagramCommandResponse lineDeleted(
            Long workspaceId,
            LineCommandResult.LineDeleted result
    ) {
        DiagramMutationResult mutationResult = emptyDiagramMutation();

        return DiagramCommandResponse.schemaChanged(
                "line deleted",
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                fullSync(workspaceId).withRemovedLineIds(result.deletedLineIds()),
                List.of(),
                false
        );
    }

    private LineCommandSync lineUpdateSync(Long workspaceId, LineCommandResult.LineUpdated result) {
        if (result.nextBlankLine() != null) {
            return syncByBlankLineInserted(workspaceId, result.nextBlankLine());
        }

        if (!result.deletedLineIds().isEmpty()) {
            return fullSync(workspaceId).withRemovedLineIds(result.deletedLineIds());
        }

        return LineCommandSync.empty();
    }

    private LineCommandSync syncByBlankLineInserted(
            Long workspaceId,
            LineCommandResult.BlankLineInserted blankLine
    ) {
        return blankLine == null
                ? LineCommandSync.empty()
                : syncByLineIds(workspaceId, List.of(blankLine.lineId()));
    }

    private LineCommandSync syncByLineIds(Long workspaceId, List<String> changedLineIds) {
        if (changedLineIds == null || changedLineIds.isEmpty()) {
            return fullSync(workspaceId);
        }

        List<LineStateResponse> changedLines = workSpaceLineQueryService.getLineStatesByLineIds(workspaceId, changedLineIds);
        List<LineMappingSnapshot> changedMappings = workSpaceLineQueryService.getLineMappingsByLineIds(workspaceId, changedLineIds);
        return LineCommandSync.changed(
                workSpaceLineQueryService.getLineStates(workspaceId),
                workSpaceLineQueryService.getLineMappings(workspaceId),
                changedLines,
                changedMappings
        );
    }

    private LineCommandSync fullSync(Long workspaceId) {
        return LineCommandSync.full(
                workSpaceLineQueryService.getLineStates(workspaceId),
                workSpaceLineQueryService.getLineMappings(workspaceId)
        );
    }

    private DiagramMutationResult emptyDiagramMutation() {
        return new DiagramMutationResult(DiagramData.empty(), List.of());
    }
}
