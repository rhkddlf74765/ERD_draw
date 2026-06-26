package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.DiagramResponse;
import com.example.ERD_generator.controller.workspace.dto.DiagramSaveRequest;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.workSpace.WorkSpaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/diagrams")
@RequiredArgsConstructor
@Tag(name = "Workspace Diagrams", description = "Persisted diagram state APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkspaceDiagramController {

    private final WorkSpaceService workSpaceService;

    @PutMapping
    @Transactional
    @Operation(summary = "Save diagram state", description = "Persists ERD or relational diagram node and edge state for a workspace.")
    public ResponseEntity<DiagramResponse> saveDiagram(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody DiagramSaveRequest request
    ) {
        return ResponseEntity.ok(workSpaceService.saveDiagram(userDetails.getId(), workspaceId, request));
    }
}
