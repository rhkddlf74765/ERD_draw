package com.example.ERD_generator.applicationLayer;

import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.application.dto.responseDTO.LineCommandSync;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.diagram.DiagramMutationResult;
import com.example.ERD_generator.diagram.service.ErdDiagramService;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineReadService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 스키마 command 결과를 클라이언트 응답 DTO로 변환한다.
 * <p>
 * {@link SchemaCommandService}가 응답 DTO 조립 책임을 갖지 않도록 라인 동기화 조회와
 * 다이어그램 mutation 적용 후 {@link DiagramCommandResponse} 정적 팩토리를 호출한다.
 */
@Component
@RequiredArgsConstructor
public class SchemaCommandResponseAssembler {

    private final ErdDiagramService erdDiagramService;
    private final WorkSpaceLineReadService workSpaceLineReadService;

    /**
     * 스키마 command 결과를 응답 DTO로 변환한다.
     *
     * @param workspaceId 워크스페이스 id
     * @param result 스키마 command 결과
     * @return 클라이언트 동기화 응답
     */
    public DiagramCommandResponse toResponse(Long workspaceId, SchemaCommandResult result) {
        if (result instanceof SchemaCommandResult.BlankLineInserted blankLineInserted) {
            return blankLineInserted(workspaceId, blankLineInserted);
        }
        if (result instanceof SchemaCommandResult.LineCreated lineCreated) {
            return lineCreated(workspaceId, lineCreated);
        }
        if (result instanceof SchemaCommandResult.LineUpdated lineUpdated) {
            return lineUpdated(workspaceId, lineUpdated);
        }
        if (result instanceof SchemaCommandResult.LineDeleted lineDeleted) {
            return lineDeleted(workspaceId, lineDeleted);
        }
        throw new IllegalArgumentException("Unsupported schema command result: " + result);
    }

    private DiagramCommandResponse blankLineInserted(
            Long workspaceId,
            SchemaCommandResult.BlankLineInserted result
    ) {
        return DiagramCommandResponse.lineOnly(
                result.message(),
                syncByLineIds(workspaceId, result.changedLineIds()),
                result.rebaseRequired()
        );
    }

    private DiagramCommandResponse lineCreated(
            Long workspaceId,
            SchemaCommandResult.LineCreated result
    ) {
        DiagramMutationResult mutationResult = erdDiagramService.applyMutation(
                workspaceId,
                result.elementIdsToUpsert(),
                List.of()
        );

        return DiagramCommandResponse.schemaChanged(
                result.message(),
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                syncByLineIds(workspaceId, result.lineIdsToSync()),
                List.of(),
                result.rebaseRequired()
        );
    }

    private DiagramCommandResponse lineUpdated(
            Long workspaceId,
            SchemaCommandResult.LineUpdated result
    ) {
        DiagramMutationResult mutationResult = erdDiagramService.applyMutation(
                workspaceId,
                result.elementIdsToUpsert(),
                result.elementIdsToRemove()
        );

        return DiagramCommandResponse.schemaChanged(
                result.message(),
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                syncByLineIds(workspaceId, result.lineIdsToSync()),
                List.of(),
                result.rebaseRequired()
        );
    }

    private DiagramCommandResponse lineDeleted(
            Long workspaceId,
            SchemaCommandResult.LineDeleted result
    ) {
        DiagramMutationResult mutationResult = erdDiagramService.applyMutation(
                workspaceId,
                List.of(),
                result.removedElementIds()
        );

        return DiagramCommandResponse.schemaChanged(
                result.message(),
                mutationResult.patch(),
                mutationResult.removedNodeIds(),
                fullSync(workspaceId).withRemovedLineIds(result.removedLineIds()),
                result.removedLineNumbers(),
                result.rebaseRequired()
        );
    }

    private LineCommandSync syncByLineIds(Long workspaceId, List<String> changedLineIds) {
        if (changedLineIds == null || changedLineIds.isEmpty()) {
            return fullSync(workspaceId);
        }

        List<LineStateResponse> changedLines = workSpaceLineReadService.그러므getLineStatesByLineIds(workspaceId, changedLineIds);
        List<LineMappingSnapshot> changedMappings = workSpaceLineReadService.getLineMappingsByLineIds(workspaceId, changedLineIds);
        return LineCommandSync.changed(
                workSpaceLineReadService.getLineStates(workspaceId),
                workSpaceLineReadService.getLineMappings(workspaceId),
                changedLines,
                changedMappings
        );
    }

    private LineCommandSync fullSync(Long workspaceId) {
        return LineCommandSync.full(
                workSpaceLineReadService.getLineStates(workspaceId),
                workSpaceLineReadService.getLineMappings(workspaceId)
        );
    }
}
