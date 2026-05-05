package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.SchemaCommandService;
import com.example.ERD_generator.application.dto.responseDTO.DiagramCommandResponse;
import com.example.ERD_generator.controller.workspace.WorkspaceAccessService;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
@RequiredArgsConstructor
@Tag(name = "Workspace SQL Commands", description = "SQL generation APIs for a workspace.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceSqlCommandController {

    private final SchemaCommandService schemaCommandService;
    private final WorkspaceAccessService workspaceAccessService;

    @PostMapping("/sql")
    @Transactional
    @Operation(summary = "Generate SQL", description = "Generates SQL from the current relational model tables in the workspace.")
    public ResponseEntity<DiagramCommandResponse> getSql(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        workspaceAccessService.ensureSelectedWorkspace(userDetails, workspaceId);
        return ResponseEntity.ok(schemaCommandService.getSql(workspaceId));
    }
}
