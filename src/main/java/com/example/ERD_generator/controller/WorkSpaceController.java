package com.example.ERD_generator.controller;

import com.example.ERD_generator.controller.workspace.dto.WorkSpaceResponse;
import com.example.ERD_generator.controller.workspace.dto.WorkSpaceUpsertRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
@RequiredArgsConstructor
@Tag(name = "Workspaces", description = "Workspace lifecycle APIs.")
@SecurityRequirement(name = "auth-token-cookie")
public class WorkSpaceController {

    private final WorkSpaceService workSpaceService;

    @PostMapping
    @Transactional
    @Operation(summary = "Create workspace", description = "Creates a new workspace for the authenticated user.")
    public ResponseEntity<WorkSpaceResponse> create(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        return ResponseEntity.ok(workSpaceService.createWorkspace(userDetails.getId(), request));
    }

    @PutMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Update workspace", description = "Updates workspace metadata such as name and SQL dialect.")
    public ResponseEntity<WorkSpaceResponse> update(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId,
            @RequestBody WorkSpaceUpsertRequest request
    ) {
        return ResponseEntity.ok(workSpaceService.updateWorkspace(userDetails.getId(), workspaceId, request));
    }

    @PostMapping("/{workspaceId}/select")
    @Transactional
    @Operation(summary = "Select workspace", description = "Marks the target workspace as selected and returns editor lines with ER diagram data.")
    public ResponseEntity<WorkSpaceResponse> select(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        return ResponseEntity.ok(workSpaceService.selectWorkspace(userDetails.getId(), workspaceId));
    }

    @DeleteMapping("/{workspaceId}")
    @Transactional
    @Operation(summary = "Delete workspace", description = "Deletes a workspace owned by the authenticated user.")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Workspace id", required = true) @PathVariable Long workspaceId
    ) {
        workSpaceService.deleteWorkspace(userDetails.getId(), workspaceId);
        return ResponseEntity.noContent().build();
    }
}
