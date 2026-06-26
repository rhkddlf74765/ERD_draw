package com.example.ERD_generator.controller;

import com.example.ERD_generator.user.workSpace.workSpaceLine.dto.request.LineCommandRequest;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.ParsedDTO;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.application.dto.responseDTO.LineCommandPatch;
import com.example.ERD_generator.application.dto.responseDTO.LineMappingSnapshot;
import com.example.ERD_generator.application.dto.responseDTO.LineStateResponse;
import com.example.ERD_generator.applicationLayer.SchemaCommandResult;
import com.example.ERD_generator.applicationLayer.SchemaCommandService;
import com.example.ERD_generator.applicationLayer.WorkSpaceLineQueryService;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.diagram.domain.DiagramData;
import com.example.ERD_generator.parser.erdParser.SingleLineParser;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.WorkSpaceService;
import com.example.ERD_generator.diagram.DiagramMutationResult;
import com.example.ERD_generator.diagram.service.ErdDiagramService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiredArgsConstructor
@Tag(name = "Workspace Schema Commands", description = "DSL line editing and diagram rendering APIs for a workspace.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceSchemaCommandController {

    private final SchemaCommandService schemaCommandService;
    private final WorkspaceAccessService workspaceAccessService;
    private final SingleLineParser singleLineParser;
    private final ErdDiagramService erdDiagramService;
    private final WorkSpaceLineQueryService workSpaceLineQueryService;
    private final WorkSpaceService workSpaceService;

    @PostMapping("/lines")
    @Transactional
    @Operation(summary = "Create DSL line", description = "Parses a new DSL line, updates the ERD model, and returns the current diagram state.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Line created"),
            @ApiResponse(responseCode = "400", description = "Invalid DSL input", content = @Content(schema = @Schema(implementation = com.example.ERD_generator.exception.GlobalExceptionHandler.SimpleMessageResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public ResponseEntity<DiagramCommandResponse> createLine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody LineCommandRequest request
    ) throws ParseException {

        // 해당되는 워크스페이스를 불러온다.
        WorkSpace workSpace = workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);

        String content = request.content() == null ? "" : request.content().trim();

        Integer displayLineNumber = request.lineId() != null && !request.lineId().isBlank()
                ? workSpaceLineQueryService.resolveDisplayLineNumber(workspaceId, request.lineId())
                : request.lineNumber();

        ParsedDTO parsedDTO = content.isBlank()
                ? null
                : singleLineParser.parse(content, displayLineNumber == null ? 0 : displayLineNumber);

        SchemaCommandResult result = schemaCommandService.createLine(workspaceId, request, parsedDTO);
        return ResponseEntity.ok(toResponse(workspaceId, result));
    }

    @DeleteMapping("/lines/{lineId}")
    @Transactional
    @Operation(summary = "Delete DSL line", description = "Deletes a DSL line and returns the updated diagram state.")
    public ResponseEntity<DiagramCommandResponse> deleteLine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Line id to delete", required = true) @PathVariable String lineId
    ) {
        workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        SchemaCommandResult result = schemaCommandService.deleteLine(workspaceId, lineId, parseLineNumber(lineId));
        return ResponseEntity.ok(toResponse(workspaceId, result));
    }

    private DiagramCommandResponse toResponse(Long workspaceId, SchemaCommandResult result) {
        DiagramData diagramData = null;
        boolean diagramDelta = false;
        List<String> removedDiagramNodeIds = List.of();
        List<LineStateResponse> lines = List.of();
        List<LineMappingSnapshot> lineMappings = List.of();
        List<LineCommandPatch> lineCommands = new ArrayList<>();

        if (result.syncDiagram()) {
            DiagramMutationResult mutationResult = erdDiagramService.applyMutation(
                    workspaceId,
                    result.upsertElementIds(),
                    result.removedElementIds()
            );
            diagramData = mutationResult.patch();
            removedDiagramNodeIds = mutationResult.removedNodeIds();
            diagramDelta = true;
        }

        if (!result.changedLineIds().isEmpty()) {
            List<LineStateResponse> changedLines = workSpaceService.getLineStatesByLineIds(workspaceId, result.changedLineIds());
            List<LineMappingSnapshot> changedMappings = workSpaceService.getLineMappingsByLineIds(workspaceId, result.changedLineIds());
            lines = workSpaceService.getLineStates(workspaceId);
            lineMappings = workSpaceService.getLineMappings(workspaceId);
            for (LineStateResponse line : changedLines) {
                lineCommands.add("".equals(line.content()) ? LineCommandPatch.insert(line) : LineCommandPatch.update(line));
            }
            changedMappings.forEach(mapping -> lineCommands.add(LineCommandPatch.updateMapping(mapping)));
        } else if (!result.upsertElementIds().isEmpty()) {
            List<LineStateResponse> changedLines = workSpaceService.getLineStatesByElementIds(workspaceId, result.upsertElementIds());
            List<LineMappingSnapshot> changedMappings = workSpaceService.getLineMappingsByElementIds(workspaceId, result.upsertElementIds());
            lines = workSpaceService.getLineStates(workspaceId);
            lineMappings = workSpaceService.getLineMappings(workspaceId);
            changedLines.forEach(line -> lineCommands.add(LineCommandPatch.update(line)));
            changedMappings.forEach(mapping -> lineCommands.add(LineCommandPatch.updateMapping(mapping)));
        } else {
            lines = workSpaceService.getLineStates(workspaceId);
            lineMappings = workSpaceService.getLineMappings(workspaceId);
        }

        result.removedLineIds().forEach(lineId -> lineCommands.add(LineCommandPatch.remove(lineId)));

        return new DiagramCommandResponse(
                result.message(),
                diagramData,
                diagramDelta,
                removedDiagramNodeIds,
                null,
                null,
                List.of(),
                List.of(),
                lines,
                lineMappings,
                result.removedLineNumbers(),
                lineCommands,
                result.rebaseRequired()
        );
    }

    private Integer parseLineNumber(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
