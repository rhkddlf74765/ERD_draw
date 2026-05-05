package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SchemaCommandService;
import com.example.ERD_generator.application.dto.requestDTO.LineCommandRequest;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.text.ParseException;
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
        workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        return ResponseEntity.ok(schemaCommandService.createLine(workspaceId, request));
    }

    @DeleteMapping("/lines/{lineNumber}")
    @Transactional
    @Operation(summary = "Delete DSL line", description = "Deletes a DSL line and returns the updated diagram state.")
    public ResponseEntity<DiagramCommandResponse> deleteLine(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @Parameter(description = "Line number to delete", required = true) @PathVariable int lineNumber
    ) {
        workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        return ResponseEntity.ok(schemaCommandService.deleteLine(workspaceId, lineNumber));
    }
}
